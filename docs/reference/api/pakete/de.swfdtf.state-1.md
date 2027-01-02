# `de.swfdtf.state`: AccessibilityProfileShare bis FactionReputationSystem.ReputationEvent

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AccessibilityProfileShare`

```text
final class AccessibilityProfileShare
```

Tragbares Profil aus Komfort-, Farbsicht-, Schrift-, Tasten- und HUD-Einstellungen (`#1974`): als JSON oder als Code-Zeile `{@value #PREFIX}`…, die ein anderes KAGAYAKI-Spiel einliest. Spielspezifisches (Sprache, Lautstärken der Kanäle, Geräteprofil) bleibt draußen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PREFIX` | `String` | `"KGA1:"` | Vorsatz der Code-Zeile. |
| `FIELDS` | `List<String>` | – | Übernommene Felder von `PreferencesState`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String exportJson(PreferencesState preferences, Map<String, Integer> keys)` | Schreibt das Profil als kompaktes JSON. | `preferences`: Einstellungen<br>`keys`: Aktion auf Tastencode (etwa `KeybindingRemapper::snapshotBindings`) oder `null` | JSON | – |
| `static String exportCode(PreferencesState preferences, Map<String, Integer> keys)` | Schreibt das Profil als Code-Zeile. | `preferences`: Einstellungen<br>`keys`: Aktion auf Tastencode oder `null` | Code | – |
| `static void importProfile(String profile, PreferencesState preferences, Map<String, Integer> known, ObjIntConsumer<String> bind)` | Übernimmt ein Profil. Unbekannte Felder und Aktionen werden übergangen, fehlende bleiben, wie sie sind. | `profile`: JSON oder Code-Zeile<br>`preferences`: Ziel-Einstellungen<br>`known`: Belegung des Ziels oder `null`: nur ihre Aktionen werden übernommen<br>`bind`: belegt eine Aktion neu, etwa `KeybindingRemapper::bind` | – | `IllegalArgumentException`: wenn der Text kein Profil ist; dann ändert sich nichts |

## `AchievementBackend`

```text
interface AchievementBackend
```

Slim SPI interface (without `I`-prefix) decoupling persistent achievements from external platform backends such as Steamworks, Epic Online Services, or local offline storage (`#0554`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | Returns the human-readable backend identifier (e.g. `"offline"`, `"steamworks"`). | – | backend name | – |
| `boolean isAvailable()` | Returns whether this backend is currently initialized and able to accept unlock sync calls. | – | `true` when backend is ready | – |
| `boolean syncUnlock(String achievementId, Instant unlockedAt)` | Synchronizes an achievement unlock event with the backend. | `achievementId`: unique achievement identifier<br>`unlockedAt`: UTC timestamp when unlocked | `true` if the sync succeeded or was already recorded | – |
| `boolean resetAll()` | Resets achievement state on the backend when supported (primarily for testing). | – | `true` if reset succeeded | – |

## `AchievementBackend.OfflineAchievementBackend`

```text
static final class AchievementBackend.OfflineAchievementBackend implements AchievementBackend
```

Pure-Java offline `AchievementBackend` requiring zero native libraries.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OfflineAchievementBackend()` | Creates a new `OfflineAchievementBackend`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `boolean isAvailable()` | – | – | – | – |
| `boolean syncUnlock(String achievementId, Instant unlockedAt)` | – | `achievementId`<br>`unlockedAt` | – | – |
| `boolean resetAll()` | – | – | – | – |
| `Map<String, Instant> getSyncedUnlocks()` | Returns an immutable view of achievement IDs synced through this backend. | – | map of achievement ID to unlock timestamp | – |

## `AchievementManager`

```text
class AchievementManager
```

Manages achievement definitions, persistent unlock status via `PersistentAccess`, toast notification queuing, and optional real-time unlock callbacks. Thread-safe across gameplay, script runtime, and UI rendering threads. Duplicate unlock requests for an already unlocked achievement are ignored so toast notifications are never emitted more than once across sessions. `#4051`: zusätzlich inkrementelle Fortschrittszähler (`registerCounter`, `addProgress`), sofortige Trigger-Bedingungen (`registerTrigger`, `evaluateTriggers`), Unlock-Zeitstempel (`unlockTime`) und eine account-weite Profil-Datei (`attachProfile`), die unabhängig von Save-Slots bestehen bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AchievementManager(PersistentAccess persistentAccess)` | Creates an `AchievementManager` backed by the specified persistent store. | `persistentAccess`: cross-save persistent storage implementation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setBackend(AchievementBackend backend)` | Attaches an optional external or offline `AchievementBackend` (`#0554`). | `backend`: backend implementation (null resets to offline default) | – | – |
| `AchievementBackend getBackend()` | Returns the currently configured `AchievementBackend`. | – | active achievement backend | – |
| `void register(AchievementManager.AchievementDef achievement)` | Registers or updates an achievement definition in declaration order. | `achievement`: achievement definition to register | – | – |
| `boolean unlock(String id)` | Unlocks an achievement in `PersistentAccess`. If the achievement was not previously unlocked, a new `AchievementToast` is pushed onto the notification queue and the configured unlock listener (if any) is invoked. Repeated calls for an already unlocked achievement are no-ops and return `false`. | `id`: achievement identifier | `true` if newly unlocked, `false` if already unlocked or invalid | – |
| `boolean isUnlocked(String id)` | Returns whether the given achievement is marked unlocked in `PersistentAccess`. | `id`: achievement identifier | `true` if unlocked | – |
| `Optional<AchievementManager.AchievementToast> pollToast()` | Retrieves and removes the oldest pending `AchievementToast` from the queue. | – | next toast notification, or `Optional#empty()` if the queue is empty | – |
| `List<AchievementManager.AchievementDef> getAllAchievements()` | Returns an immutable snapshot list of all registered achievements in registration order. | – | list of registered achievement definitions | – |
| `int getUnlockedCount()` | Counts how many registered achievements are currently unlocked. | – | unlocked registered achievement count | – |
| `int getTotalCount()` | Returns the total number of registered achievements. | – | total registered achievement count | – |
| `void setOnUnlockListener(Consumer<AchievementManager.AchievementToast> listener)` | Sets or clears a listener notified immediately whenever an achievement is newly unlocked. | `listener`: consumer receiving the generated `AchievementToast`, or `null` to clear | – | – |
| `void attachProfile(AchievementProfileStore store)` | Bindet die account-weite Profil-Datei (`#4051`). Bereits im Profil freigeschaltete Achievements gelten sofort als freigeschaltet (und werden nie erneut gemeldet), Fortschrittszähler werden geladen; bisher nur im `PersistentAccess` stehende Unlocks werden ins Profil übernommen. | `store`: geöffnetes Profil | – | – |
| `void registerCounter(String id, long target)` | Registriert ein Zähler-Achievement, das beim Erreichen von `target` automatisch freigeschaltet wird. | `id`: Achievement-ID<br>`target`: Zielwert (&gt; 0) | – | – |
| `long addProgress(String id, long delta)` | Erhöht den Fortschrittszähler eines Achievements (im Profil persistiert) und schaltet es beim Erreichen des Ziels frei. Bei bereits freigeschalteten Achievements ändert sich nichts. | `id`: Achievement-ID (muss via `registerCounter` registriert sein)<br>`delta`: Zuwachs (&ge; 0) | Zählerstand nach dem Aufruf | – |
| `long getProgress(String id)` | Aktueller Fortschrittszähler eines Achievements. | `id`: Achievement-ID | Zählerstand (0, wenn kein Zähler registriert) | – |
| `void registerTrigger(String id, BooleanSupplier condition)` | Registriert eine sofortige Trigger-Bedingung: sobald sie bei `evaluateTriggers()` `true` liefert, wird das Achievement freigeschaltet. | `id`: Achievement-ID<br>`condition`: Bedingung (muss nebenwirkungsfrei und schnell sein) | – | – |
| `int evaluateTriggers()` | Wertet alle Trigger-Bedingungen noch nicht freigeschalteter Achievements aus. | – | Anzahl der dabei neu freigeschalteten Achievements | – |
| `Optional<Instant> unlockTime(String id)` | Zeitpunkt der Freischaltung (aus dem Profil, sonst aus dieser Sitzung). | `id`: Achievement-ID | Zeitstempel oder leer, wenn nicht (mit bekanntem Zeitpunkt) freigeschaltet | – |

## `AchievementManager.AchievementDef`

```text
static final record AchievementManager.AchievementDef
```

Immutable definition of a game achievement.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique achievement identifier (non-null, non-blank) |
| `title` | `String` | display title shown in UI and toast popups |
| `description` | `String` | achievement description or unlock criteria |
| `iconPath` | `String` | relative asset path to the achievement icon |
| `hidden` | `boolean` | whether details should be concealed in UI until unlocked |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AchievementDef(String id, String title, String description, String iconPath, boolean hidden)` | Validates and normalizes achievement metadata fields. | `id`<br>`title`<br>`description`<br>`iconPath`<br>`hidden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String iconPath()` | – | – | – | – |
| `boolean hidden()` | – | – | – | – |

## `AchievementManager.AchievementToast`

```text
static final record AchievementManager.AchievementToast
```

Queued notification payload emitted when an achievement is newly unlocked.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `achievement` | `AchievementManager.AchievementDef` | metadata of the unlocked achievement |
| `unlockedAt` | `Instant` | UTC timestamp when the unlock occurred |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AchievementToast(AchievementManager.AchievementDef achievement, Instant unlockedAt)` | Ensures toast payload integrity. | `achievement`<br>`unlockedAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AchievementManager.AchievementDef achievement()` | – | – | – | – |
| `Instant unlockedAt()` | – | – | – | – |

## `AchievementProfileStore`

```text
final class AchievementProfileStore
```

Account-weite Profil-Datei für Achievements (`#4051`): Unlock-Zeitstempel und inkrementelle Fortschrittszähler in einer eigenen JSON-Datei, getrennt von Spielständen (`.ksav`) und vom `PersistentState`. Das Löschen eines Save-Slots (oder des ganzen Save-Ordners) berührt die Datei nie. Jede Änderung wird atomar (`.tmp` + Rename) geschrieben. Thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `int` | `1` | Aktuelle Dateiformat-Version. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AchievementProfileStore open(Path file)` | Lädt die Profil-Datei oder legt ein leeres Profil an, wenn sie noch nicht existiert. | `file`: Pfad der Profil-Datei (Elternordner wird beim Speichern angelegt) | geladenes Profil | `IOException`: wenn die vorhandene Datei nicht gelesen oder geparst werden kann |
| `Path file()` | Pfad der Profil-Datei. | – | Dateipfad | – |
| `boolean isUnlocked(String id)` | Prüft, ob ein Achievement im Profil freigeschaltet ist. | `id`: Achievement-ID | `true` wenn freigeschaltet | – |
| `Optional<Instant> unlockTime(String id)` | Unlock-Zeitpunkt eines Achievements. | `id`: Achievement-ID | Zeitstempel oder leer, wenn nicht freigeschaltet | – |
| `boolean unlock(String id, Instant at)` | Schaltet ein Achievement frei und speichert sofort; ein bereits freigeschaltetes bleibt unverändert. | `id`: Achievement-ID<br>`at`: Zeitpunkt der Freischaltung | `true` wenn neu freigeschaltet | – |
| `long progress(String id)` | Aktueller Fortschrittszähler. | `id`: Achievement-ID | Zähler (0, wenn unbekannt) | – |
| `void setProgress(String id, long value)` | Setzt den Fortschrittszähler und speichert. | `id`: Achievement-ID<br>`value`: neuer Zähler | – | – |
| `Map<String, Long> unlockedSnapshot()` | Unveränderliche Kopie aller Unlock-Zeitstempel (Epoch-Millis). | – | Map ID auf Zeitstempel | – |

## `AdaptiveRollbackWindowManager`

```text
final class AdaptiveRollbackWindowManager
```

Rollback history that thins out with age: the last 100 steps all, the 1,000 before every tenth, older ones only chapter starts, always below a byte budget (`#2325`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BUDGET` | `long` | `16777216` | Default memory limit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveRollbackWindowManager(long budget)` | Creates a window. | `budget`: byte limit for the stored states | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long step, byte[] state, boolean chapterStart)` | Records a step; steps from this one on are discarded first. | `step`: step number, normally the previous one plus one<br>`state`: state<br>`chapterStart`: keep as long-term keyframe | – | – |
| `Map.Entry<Long, byte[]> floor(long step)` | The newest kept state at or before a step. | `step`: wanted step | step and state, or `null` if older than the history | – |
| `long bytes()` | Memory held by the states. | – | bytes | – |

## `AntiRollbackMonotonicCounter`

```text
final class AntiRollbackMonotonicCounter
```

Locally kept save counter for protected campaign modes (`#2285`): a save carrying a lower counter than the highest one seen is an outdated copy. Not thread-safe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_JUMP` | `long` | `1000000` | Largest plausible step ahead, far beyond the saves of any play-through. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AntiRollbackMonotonicCounter(Path file)` | Opens the counter. | `file`: counter file, kept outside the synced saves | `IOException`: if it cannot be read |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long next()` | Counter for the header of the next save; it is stored before it is handed out. | – | new highest value | `IOException`: if it cannot be stored |
| `AntiRollbackMonotonicCounter.Check check(long saveCounter, boolean strict)` | Checks the counter of a save about to be loaded. | `saveCounter`: counter from the save header<br>`strict`: whether outdated saves are refused | decision | `IOException`: if a newer counter cannot be stored |

## `AntiRollbackMonotonicCounter.Check`

```text
static final record AntiRollbackMonotonicCounter.Check
```

Outcome of a load check.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `accepted` | `boolean` | whether the save may be loaded |
| `warning` | `Optional<String>` | message for the player if the save is outdated |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Check(boolean accepted, Optional<String> warning)` | – | `accepted`<br>`warning` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean accepted()` | – | – | – | – |
| `Optional<String> warning()` | – | – | – | – |

## `Argon2id`

```text
final class Argon2id
```

Argon2id (Version `0x13`) nach RFC 9106 in reinem Java (`#2240`). Speicherintensive Passwort-Schlüsselableitung; Spuren werden sequenziell berechnet (Ergebnis identisch zur parallelen Referenz). Bei `t=3, m=65536 KiB` werden 64 MiB Heap belegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERSION` | `int` | `19` | Argon2-Version 1.3. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] hash(byte[] password, byte[] salt, Argon2id.Params params)` | Leitet einen Schlüssel ohne Secret und Associated Data ab. | `password`: Passwort/Passphrase<br>`salt`: Salt (≥ 8 Bytes empfohlen)<br>`params`: Kostenparameter | Tag der Länge `params.tagLength()` | – |
| `static byte[] hash(byte[] password, byte[] salt, byte[] secret, byte[] associatedData, Argon2id.Params params)` | Leitet einen Schlüssel vollständig nach RFC 9106 ab. | `password`: Passwort `P`<br>`salt`: Salt `S`<br>`secret`: optionales Secret `K`<br>`associatedData`: optionale Zusatzdaten `X`<br>`params`: Kostenparameter | Tag der Länge `params.tagLength()` | – |

## `Argon2id.Params`

```text
static final record Argon2id.Params
```

Kostenparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `iterations` | `int` | Durchläufe `t` (≥ 1) |
| `memoryKiB` | `int` | Speicher `m` in KiB (≥ 8·p) |
| `parallelism` | `int` | Spuren `p` (1–255) |
| `tagLength` | `int` | Ausgabelänge in Bytes (≥ 4) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Params(int iterations, int memoryKiB, int parallelism, int tagLength)` | Prüft die Parameter. | `iterations`<br>`memoryKiB`<br>`parallelism`<br>`tagLength` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int iterations()` | – | – | – | – |
| `int memoryKiB()` | – | – | – | – |
| `int parallelism()` | – | – | – | – |
| `int tagLength()` | – | – | – | – |

## `AtomicMultiFileCommitBundle`

```text
final class AtomicMultiFileCommitBundle
```

Updates several files of one directory together (`#2356`): old contents are kept aside under a durable journal, and `recover` puts them back if the commit did not finish.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void commit(Path directory, Map<String, byte[]> files)` | Writes all files or, after recovery, none. | `directory`: directory<br>`files`: content per plain file name | – | `IOException`: on write errors |
| `static boolean recover(Path directory)` | Rolls an interrupted commit back. Call at start-up. | `directory`: directory | `true` if something was rolled back | `IOException`: on file errors |

## `AuditTrailExportCsv`

```text
final class AuditTrailExportCsv
```

Chronological RFC 4180 export of profile events for QA sign-off (`#2400`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<AuditTrailExportCsv.Event> achievements(AchievementProfileStore store)` | All unlocked achievements of a profile. | `store`: profile | events | – |
| `static String toCsv(List<AuditTrailExportCsv.Event> events)` | Writes the table; events without time come first. | `events`: events | CSV with header and CRLF line ends | – |

## `AuditTrailExportCsv.Event`

```text
static final record AuditTrailExportCsv.Event
```

One event.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `Instant` | time, `null` if the profile does not record it |
| `type` | `String` | for example `achievement`, `ending`, `migration` |
| `id` | `String` | id |
| `detail` | `String` | free text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(Instant time, String type, String id, String detail)` | – | `time`<br>`type`<br>`id`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant time()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `AutoCipherSelector`

```text
final class AutoCipherSelector
```

Seals with AES-256-GCM where the VM has AES instructions, otherwise with XChaCha20-Poly1305, and records the choice in the first byte so that every platform can open both (`#2291`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AutoCipherSelector.CipherId preferred()` | The cipher for this machine. | – | AES if the VM uses hardware AES | – |
| `static byte[] seal(AutoCipherSelector.CipherId cipher, byte[] key, byte[] plaintext)` | Encrypts. | `cipher`: cipher<br>`key`: 32 bytes<br>`plaintext`: content | id, nonce and ciphertext | – |
| `static byte[] open(byte[] key, byte[] sealed)` | Decrypts with the cipher named in the header. | `key`: 32 bytes<br>`sealed`: output of `seal` | content | `GeneralSecurityException`: if unknown, damaged or the wrong key |

## `AutoCipherSelector.CipherId`

```text
static final enum AutoCipherSelector.CipherId
```

Supported ciphers; the ordinal is the header id.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AES_256_GCM` | AES-256 in GCM mode. |
| `XCHACHA20_POLY1305` | XChaCha20-Poly1305. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AutoCipherSelector.CipherId[] values()` | – | – | – | – |
| `static AutoCipherSelector.CipherId valueOf(String name)` | – | `name` | – | – |

## `AutoPruneTempBranches`

```text
final class AutoPruneTempBranches
```

Drops expired auto and quick save dead ends once the ring limit is exceeded (`#2268`). Only childless nodes listed as temporary are candidates; protected nodes (manual saves, endings) stay.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ContentHash> prune(MerkleTimelineDag dag, List<ContentHash> temporary, Set<ContentHash> protectedIds, int limit)` | Prunes the oldest temporary leaves. | `dag`: timeline to prune in place<br>`temporary`: auto and quick save nodes, oldest first<br>`protectedIds`: manual saves and ending nodes<br>`limit`: number of temporary leaves to keep | removed node ids, oldest first | – |

## `AutoReadController`

```text
class AutoReadController
```

Dynamic characters-per-second (CPS) based auto-read pacing controller for Visual Novel dialogue. Computes a per-line reading delay from a configurable base delay plus a per-character duration: `targetWaitSeconds = baseDelaySeconds + (textLength * secondsPerChar)`. When enabled, the remaining wait timer counts down once the dialogue typewriter has finished revealing the line, and signals advancement once both the timer has elapsed and (if `waitForVoice` is active) voice playback has completed. Thread-safe across game-loop update and settings UI threads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BASE_DELAY_SECONDS` | `double` | `1.5` | Default base pause in seconds after typewriter completion. |
| `DEFAULT_SECONDS_PER_CHAR` | `double` | `0.04` | Default additional reading time in seconds per dialogue character (25 CPS). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoReadController()` | Creates an `AutoReadController` disabled by default with standard pacing defaults (`{@value #DEFAULT_BASE_DELAY_SECONDS}`s base delay, `{@value #DEFAULT_SECONDS_PER_CHAR}`s per character, and waiting for voice playback enabled). | – | – |
| `AutoReadController(double baseDelaySeconds, double secondsPerChar, boolean waitForVoice)` | Creates an `AutoReadController` with explicit pacing settings (initially disabled). | `baseDelaySeconds`: minimum post-reveal pause in seconds (must be finite and `>= 0`)<br>`secondsPerChar`: additional wait seconds per character (must be finite and `>= 0`)<br>`waitForVoice`: whether auto-advance must wait until voice playback finishes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean enabled)` | Enables or disables auto-read mode. | `enabled`: `true` to enable auto-read, `false` to pause/disable it | – | – |
| `boolean isEnabled()` | Returns whether auto-read mode is currently enabled. | – | `true` if enabled | – |
| `boolean toggle()` | Toggles auto-read mode between enabled and disabled. | – | the new enabled state after toggling | – |
| `void setBaseDelaySeconds(double seconds)` | Sets the minimum pause duration in seconds added to every dialogue line. | `seconds`: base delay in seconds (must be finite and `>= 0`) | – | – |
| `double getBaseDelaySeconds()` | Returns the configured base delay in seconds. | – | base delay in seconds | – |
| `void setSecondsPerChar(double seconds)` | Sets the additional reading duration in seconds per dialogue character. | `seconds`: seconds per character (must be finite and `>= 0`) | – | – |
| `double getSecondsPerChar()` | Returns the configured seconds-per-character pacing factor. | – | seconds per character | – |
| `void setWaitForVoice(boolean waitForVoice)` | Configures whether auto-read waits for active voice playback to finish before advancing. | `waitForVoice`: `true` to wait for voice completion | – | – |
| `boolean isWaitForVoice()` | Returns whether auto-read waits for voice playback to finish before advancing. | – | `true` if waiting for voice completion | – |
| `void startLine(int textLength)` | Initializes the auto-read wait timer for a newly started dialogue line. | `textLength`: visible character count of the dialogue line (must be `>= 0`) | – | – |
| `boolean update(double deltaSeconds, boolean typewriterFinished, boolean voicePlaying)` | Advances the auto-read timer and determines whether the current dialogue line should auto-advance. The wait timer only counts down while auto-read is enabled, a line is pending, and `typewriterFinished` is `true`. Once the timer reaches zero and voice playback is no longer blocking advancement, this method returns `true` once and resets the pending state until the next `startLine(int)` call. | `deltaSeconds`: elapsed frame time in seconds (must be finite and `>= 0`)<br>`typewriterFinished`: whether the dialogue typewriter effect has completed revealing text<br>`voicePlaying`: whether a voice clip for the current line is still playing | `true` once when ready to advance to the next line, `false` otherwise | – |
| `double getRemainingWaitSeconds()` | Returns the remaining wait duration in seconds for the active dialogue line. | – | remaining wait seconds (`>= 0.0`) | – |
| `void reset()` | Clears any pending line timer without altering user pacing preferences or enabled state. | – | – | – |

## `AutoSaveScheduler`

```text
final class AutoSaveScheduler
```

Thread-safe scheduler that triggers rotating auto-saves across `auto_1`..`auto_<maxSlots>` via `SaveManager` based on elapsed time and/or dialogue progression steps.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_INTERVAL_SECONDS` | `double` | `300.0` | Default auto-save time threshold in seconds (5 minutes). |
| `DEFAULT_DIALOGUE_STEP_INTERVAL` | `int` | `25` | Default number of dialogue steps before triggering an auto-save. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoSaveScheduler(SaveManager saveManager, Supplier<SaveSlotData> snapshotProvider)` | Creates an `AutoSaveScheduler` using `SaveManager#getAutoSaveSlotCount()` slots and default time/dialogue-step intervals. | `saveManager`: save manager used to persist rotating auto-save slots<br>`snapshotProvider`: supplier producing the current `SaveSlotData` snapshot | – |
| `AutoSaveScheduler(SaveManager saveManager, Supplier<SaveSlotData> snapshotProvider, int maxSlots, double intervalSeconds, int dialogueStepInterval)` | Creates an `AutoSaveScheduler` with explicit slot rotation count and trigger thresholds. | `saveManager`: save manager used to persist rotating auto-save slots<br>`snapshotProvider`: supplier producing the current `SaveSlotData` snapshot<br>`maxSlots`: number of rotating slots (`>= 1`)<br>`intervalSeconds`: elapsed seconds threshold before triggering an auto-save (`> 0`)<br>`dialogueStepInterval`: dialogue step threshold before triggering an auto-save (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordDialogueStep()` | Records a single dialogue advancement step when the scheduler is enabled. | – | – | – |
| `Optional<String> update(double deltaSeconds)` | Advances the internal timer by `deltaSeconds` and triggers a rotating auto-save if either the elapsed time threshold or dialogue step threshold has been reached. | `deltaSeconds`: elapsed frame delta in seconds (`>= 0`) | saved slot identifier wrapped in `Optional`, or `Optional#empty()` if no save occurred | – |
| `Optional<String> forceSave()` | Explicitly triggers an immediate rotating auto-save regardless of elapsed time, pending step count, or enabled state. | – | saved slot identifier wrapped in `Optional`, or `Optional#empty()` if the snapshot provider returned `null` | – |
| `int getNextSlotIndex()` | Returns the 0-based index of the next auto-save slot in `[0, maxSlots - 1]`, corresponding to `auto_<index + 1>`. | – | next 0-based rotating slot index | – |
| `int getPendingStepCount()` | Returns the number of dialogue steps accumulated since the last successful auto-save. | – | pending dialogue step count | – |
| `double getElapsedSinceLastSaveSeconds()` | Returns the elapsed time in seconds since the last successful auto-save. | – | elapsed seconds | – |
| `void setEnabled(boolean enabled)` | Enables or disables automatic time/step-triggered saves. | `enabled`: `true` to enable automatic saves | – | – |
| `boolean isEnabled()` | Returns whether automatic time/step-triggered saves are currently enabled. | – | `true` if enabled | – |
| `int getMaxSlots()` | Returns the configured number of rotating auto-save slots. | – | maximum rotating slot count | – |
| `double getIntervalSeconds()` | Returns the configured elapsed-seconds threshold between automatic saves. | – | time interval threshold in seconds | – |
| `int getDialogueStepInterval()` | Returns the configured dialogue step threshold between automatic saves. | – | dialogue step threshold | – |

## `BandwidthThrottledSyncAdapter`

```text
final class BandwidthThrottledSyncAdapter extends OutputStream
```

Token bucket around an upload stream so that a transfer does not saturate disk or network (`#2278`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BandwidthThrottledSyncAdapter(OutputStream target, long bytesPerSecond, LongSupplier nanos, LongConsumer sleepNanos)` | Wraps a stream. | `target`: receiver<br>`bytesPerSecond`: sustained rate, positive<br>`nanos`: clock<br>`sleepNanos`: waits the given time | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(int b)` | – | `b` | – | `IOException` |
| `void write(byte[] buffer, int offset, int length)` | – | `buffer`<br>`offset`<br>`length` | – | `IOException` |
| `void flush()` | – | – | – | `IOException` |
| `void close()` | – | – | – | `IOException` |

## `BatteryAwareAutoSaveThrottler`

```text
final class BatteryAwareAutoSaveThrottler
```

Holds back maintenance work on low battery; manual saves are never delayed (`#2399`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatteryAwareAutoSaveThrottler()` | Creates a throttler that assumes mains power. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void power(int percent, boolean charging, boolean powerSaver)` | Reports the power state; waiting jobs run as soon as it recovers. | `percent`: battery charge<br>`charging`: on a charger<br>`powerSaver`: energy saving mode of the system | – | – |
| `void manualSave(Runnable save)` | Runs a save the player asked for, immediately. | `save`: job | – | – |
| `void maintenance(Runnable job)` | Runs compaction or a cloud scrub now, or later on low battery. | `job`: maintenance | – | – |
| `int waiting()` | Jobs waiting for power. | – | count | – |

## `BinaryCodec`

```text
interface BinaryCodec<T>
```

Reflektionsfreier Binär-Codec für `SaveRecord`-Typen (`#2249`); Implementierungen erzeugt `SchemaRegistryCompiler` zur Compile-Zeit. Wire-Format (Protobuf-ähnlich, ohne `ObjectInputStream`): je Feld ein Varint-Tag `(FieldId << 3) | Wire-Typ` (0 = Varint/ZigZag, 1 = 64 Bit, 2 = längenpräfixiert, 5 = 32 Bit), danach der Wert; ein Tag `0` beendet das Objekt. `null`-Referenzen werden weggelassen, unbekannte Felder beim Lesen übersprungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WIRE_VARINT` | `int` | `0` | Wire-Typ Varint. |
| `WIRE_FIXED64` | `int` | `1` | Wire-Typ 64 Bit. |
| `WIRE_LENGTH` | `int` | `2` | Wire-Typ längenpräfixiert. |
| `WIRE_FIXED32` | `int` | `5` | Wire-Typ 32 Bit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void encode(T value, BinaryCodec.Writer out)` | Schreibt ein Objekt inklusive Endmarke. | `value`: Objekt<br>`out`: Ziel | – | – |
| `T decode(BinaryCodec.Reader in)` | Liest ein Objekt bis zur Endmarke. | `in`: Quelle | Objekt | `IllegalArgumentException`: bei beschädigten Daten |
| `byte[] toBytes(T value)` | Kodiert ein einzelnes Objekt. | `value`: Objekt | Bytes | – |
| `T fromBytes(byte[] bytes)` | Dekodiert ein einzelnes Objekt. | `bytes`: Bytes | Objekt | – |

## `BinaryCodec.Reader`

```text
static final class BinaryCodec.Reader
```

Leser über einem Byte-Bereich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Reader(byte[] buf, int offset, int length)` | Erzeugt einen Leser. | `buf`: Daten<br>`offset`: Start<br>`length`: Länge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasRemaining()` | Ob noch Bytes folgen. | – | `true`, solange Daten übrig sind | – |
| `int nextField()` | Liest das nächste Feld-Tag. | – | Feldnummer oder `0` am Objektende | – |
| `int readInt()` | Liest ein `int`-Feld. | – | Wert | – |
| `long readLong()` | Liest ein `long`-Feld. | – | Wert | – |
| `boolean readBoolean()` | Liest ein `boolean`-Feld. | – | Wert | – |
| `float readFloat()` | Liest ein `float`-Feld. | – | Wert | – |
| `double readDouble()` | Liest ein `double`-Feld. | – | Wert | – |
| `String readString()` | Liest ein UTF-8-`String`-Feld. | – | Wert | – |
| `byte[] readBytes()` | Liest ein `byte[]`-Feld. | – | Wert | – |
| `<V> V readRecord(BinaryCodec<V> codec)` | Liest ein verschachteltes `SaveRecord`-Feld. | `codec`: Codec des Feldtyps | Wert | – |
| `void skipField()` | Überspringt den Wert des aktuellen (unbekannten) Feldes. | – | – | – |

## `BinaryCodec.Writer`

```text
static final class BinaryCodec.Writer
```

Wachsender Byte-Puffer mit Feld-Schreibmethoden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Writer(int initialCapacity)` | Erzeugt einen Writer. | `initialCapacity`: Startkapazität in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toByteArray()` | Geschriebene Bytes. | – | Kopie des Inhalts | – |
| `int size()` | Anzahl geschriebener Bytes. | – | Größe | – |
| `void writeInt(int id, int value)` | Schreibt ein `int`-Feld (ZigZag-Varint). | `id`: Feldnummer<br>`value`: Wert | – | – |
| `void writeLong(int id, long value)` | Schreibt ein `long`-Feld (ZigZag-Varint). | `id`: Feldnummer<br>`value`: Wert | – | – |
| `void writeBoolean(int id, boolean value)` | Schreibt ein `boolean`-Feld. | `id`: Feldnummer<br>`value`: Wert | – | – |
| `void writeFloat(int id, float value)` | Schreibt ein `float`-Feld (32 Bit). | `id`: Feldnummer<br>`value`: Wert | – | – |
| `void writeDouble(int id, double value)` | Schreibt ein `double`-Feld (64 Bit). | `id`: Feldnummer<br>`value`: Wert | – | – |
| `void writeString(int id, String value)` | Schreibt ein UTF-8-`String`-Feld; `null` wird weggelassen. | `id`: Feldnummer<br>`value`: Wert oder `null` | – | – |
| `void writeBytes(int id, byte[] value)` | Schreibt ein `byte[]`-Feld; `null` wird weggelassen. | `id`: Feldnummer<br>`value`: Wert oder `null` | – | – |
| `<V> void writeRecord(int id, BinaryCodec<V> codec, V value)` | Schreibt ein verschachteltes `SaveRecord`-Feld; `null` wird weggelassen. | `id`: Feldnummer<br>`codec`: Codec des Feldtyps<br>`value`: Wert oder `null` | – | – |
| `void end()` | Schreibt die Endmarke eines Objekts. | – | – | – |

## `BinaryDeltaEncoder`

```text
final class BinaryDeltaEncoder
```

Binäre Deltas zwischen aufeinanderfolgenden `KStateV2Codec`-Keyframes (`#2228`). Segment-Ebene (`encode(byte[], byte[])`): Der Ziel-Keyframe wird als Folge von `COPY`-Operationen (Bytebereich aus dem Basis-Keyframe, per 8-Byte-Hash-Kette gefunden und in beide Richtungen verlängert) und `INSERT`-Operationen (neue Bytes) beschrieben. Knoten-Ebene (`encodeNodes(Map, Map)`): nur geänderte/neue Einträge als `KST2`-Teilabbild plus Liste entfernter Schlüssel. Beide Patch-Formate werden abschließend als Zstd-Frame (`ZstdBlockCodec`) komprimiert und tragen Ziel-Länge bzw. CRC32C zur Prüfung der verlustfreien Rekonstruktion. Patch-Format Segment-Ebene (vor Zstd): `"KD"`, LEB128 Ziel-Länge, u32 CRC32C des Ziels, dann Operationen `LEB128((len << 1) | typ)` mit `typ 0 = INSERT` (gefolgt von `len` Bytes) und `typ 1 = COPY` (gefolgt von ZigZag-LEB128 der Quellposition relativ zum Ende der vorherigen Kopie). Instanzen sind zustandslos und threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BinaryDeltaEncoder()` | Erzeugt einen Encoder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode(byte[] base, byte[] target)` | Berechnet das Segment-Delta zwischen zwei Keyframes. | `base`: vorheriger Keyframe<br>`target`: nachfolgender Keyframe | Zstd-komprimiertes Delta | – |
| `byte[] apply(byte[] base, byte[] delta)` | Rekonstruiert den Ziel-Keyframe aus Basis und Segment-Delta. | `base`: vorheriger Keyframe<br>`delta`: Delta aus `encode(byte[], byte[])` | rekonstruierter Keyframe | `IllegalArgumentException`: bei beschädigtem Delta oder falscher Basis |
| `byte[] encodeNodes(Map<String, ?> base, Map<String, ?> target)` | Berechnet das Knoten-Delta (geänderte/neue Einträge und entfernte Schlüssel) zwischen zwei Zuständen. | `base`: vorheriger Zustand<br>`target`: nachfolgender Zustand | Zstd-komprimiertes Knoten-Delta | – |
| `Map<String, Object> applyNodes(Map<String, ?> base, byte[] delta)` | Wendet ein Knoten-Delta auf einen Zustand an. | `base`: vorheriger Zustand<br>`delta`: Delta aus `encodeNodes(Map, Map)` | neuer Zustand (sortiert) | `IllegalArgumentException`: bei beschädigtem Delta |

## `BindingRateLimiter`

```text
final class BindingRateLimiter<T>
```

Bindungs-Operatoren `debounce` und `throttle` (`#1859`). Die Zeit kommt ausschließlich über `update(double)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> BindingRateLimiter<T> debounce(long millis, Consumer<? super T> sink)` | Liefert den letzten Wert erst nach `millis` Ruhe. | `millis`: Ruhezeit<br>`sink`: Empfänger | Operator | – |
| `static <T> BindingRateLimiter<T> throttle(long millis, Consumer<? super T> sink)` | Liefert höchstens einen Wert je `millis`: den ersten sofort, den letzten am Ende des Fensters. | `millis`: Fenster<br>`sink`: Empfänger | Operator | – |
| `void push(T value)` | Nimmt eine Änderung an. | `value`: neuer Wert | – | – |
| `void update(double dt)` | Schreibt die Zeit fort. | `dt`: vergangene Sekunden | – | – |
| `void flush()` | Liefert einen ausstehenden Wert sofort. | – | – | – |

## `BitPackedFlagVector`

```text
final class BitPackedFlagVector
```

Bank of story flags packed into 64-bit words (`#2254`). Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BitPackedFlagVector(int size)` | Creates a cleared bank. | `size`: number of flags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(int index, boolean value)` | Sets or clears a flag. | `index`: flag index<br>`value`: new value | – | – |
| `boolean get(int index)` | Reads a flag. | `index`: flag index | its value | – |
| `int cardinality()` | Counts the set flags. | – | number of set flags | – |
| `int size()` | Number of flags. | – | size | – |
| `long[] toWords()` | Packed words for serialization. | – | copy | – |

## `Blake2b`

```text
final class Blake2b
```

BLAKE2b nach RFC 7693 (ohne Schlüssel, Ausgabelänge 1–64 Bytes) in reinem Java; Basis-Hash von `Argon2id` (`#2240`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DIGEST_LENGTH` | `int` | `64` | Maximale Ausgabelänge in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blake2b(int digestLength)` | Erzeugt einen inkrementellen BLAKE2b-Hasher. | `digestLength`: Ausgabelänge in Bytes (1–64) | `IllegalArgumentException`: bei ungültiger Länge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] hash(int digestLength, byte[] data)` | Einmal-Hash. | `digestLength`: Ausgabelänge in Bytes (1–64)<br>`data`: Eingabe | Digest | – |
| `Blake2b update(byte[] data, int offset, int length)` | Fügt Daten hinzu. | `data`: Quelle<br>`offset`: Startindex<br>`length`: Anzahl Bytes | dieser Hasher | – |
| `Blake2b update(byte[] data)` | Fügt Daten hinzu. | `data`: Quelle | dieser Hasher | – |
| `Blake2b updateLe32(int value)` | Fügt einen 32-Bit-Wert in Little Endian hinzu. | `value`: Wert | dieser Hasher | – |
| `byte[] digest()` | Schließt den Hash ab; der Hasher ist danach nicht mehr verwendbar. | – | Digest der konfigurierten Länge | – |

## `Blake3`

```text
final class Blake3
```

Reine Java-Implementierung der kryptografischen Hashfunktion `BLAKE3` (Standard-Hash-Modus, 32-Byte-Ausgabe) als Inhaltsadresse des `MerkleTimelineDag` (`#2224`). Folgt der Referenz-Implementierung (Chunks à 1024 Byte, Blöcke à 64 Byte, binärer Merkle-Baum mit Chaining-Value-Stack). Instanzen sind nicht thread-sicher; für Einmal-Hashes `hash(byte[])` verwenden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HASH_LENGTH` | `int` | `32` | Länge eines BLAKE3-Hashes in Byte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blake3()` | Erzeugt einen neuen, leeren Hasher. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] hash(byte[] input)` | Berechnet den 32-Byte-BLAKE3-Hash der Eingabe. | `input`: Eingabedaten | 32-Byte-Hash | – |
| `Blake3 update(byte[] input, int offset, int length)` | Fügt Eingabedaten hinzu. | `input`: Quelldaten<br>`offset`: Startindex<br>`length`: Anzahl Bytes | dieser Hasher | – |
| `byte[] digest()` | Liefert den 32-Byte-Hash aller bisher hinzugefügten Daten (der Hasher bleibt unverändert). | – | 32-Byte-Hash | – |

## `BranchingTimelineStore`

```text
final class BranchingTimelineStore
```

DAG-basierter Verlauf für Multi-Ending-Routen (`#2232`). Jeder Checkpoint ist ein Knoten im `MerkleTimelineDag`. `choose` hängt nach einer `menu`-Entscheidung einen Kind-Knoten mit `TimelineNode.ChoiceEdge` an den aktuellen Kopf, `load` setzt den Kopf auf einen älteren Knoten zurück, ohne etwas zu löschen. Eine abweichende Entscheidung nach dem Laden erzeugt dadurch einen permanenten Geschwister-Ast; bereits erreichte Endings und ihre vollständige Vorgeschichte bleiben erhalten. Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BranchingTimelineStore()` | Erzeugt einen Store mit eigenem DAG. | – | – |
| `BranchingTimelineStore(MerkleTimelineDag dag)` | Erzeugt einen Store über einem vorhandenen DAG. | `dag`: Ziel-DAG | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineNode start(String label, Map<String, ?> state)` | Legt den Wurzel-Checkpoint an (Spielbeginn). | `label`: Beschreibung<br>`state`: Anfangszustand | Wurzelknoten | – |
| `TimelineNode advance(String label, Map<String, ?> state)` | Hängt einen linearen Checkpoint (ohne Auswahl) an den Kopf. | `label`: Beschreibung<br>`state`: Zustand | neuer (oder inhaltsgleich vorhandener) Kopf | – |
| `TimelineNode enterChapter(String chapter, Map<String, ?> state)` | Hängt einen Kapitelanfang an den Kopf und merkt ihn unter seinem Namen. | `chapter`: Kapitelname<br>`state`: Zustand | Kapitelknoten | – |
| `TimelineNode choose(String menuId, int optionIndex, String optionLabel, Map<String, ?> state)` | Hängt das Ergebnis einer `menu`-Entscheidung als Kind an den Kopf. | `menuId`: ID des Auswahlmenüs<br>`optionIndex`: gewählte Option<br>`optionLabel`: Optionstext<br>`state`: Zustand nach der Wahl | neuer Kopf | – |
| `Map<String, Object> load(ContentHash nodeId)` | Lädt einen älteren Checkpoint: Der Kopf springt zurück, kein Knoten wird entfernt. | `nodeId`: Zielknoten | Zustand des Zielknotens | – |
| `ContentHash markEnding(String endingId)` | Markiert den aktuellen Kopf als erreichtes Ending (bleibt dauerhaft erhalten). | `endingId`: Ending-ID | Ending-Knoten | – |
| `ContentHash head()` | Liefert den aktuellen Kopf. | – | Kopf-ID | – |
| `ContentHash root()` | Liefert die Wurzel. | – | Wurzel-ID | – |
| `List<ContentHash> children(ContentHash nodeId)` | Liefert die Kind-Äste eines Knotens in Anlage-Reihenfolge. | `nodeId`: Knoten | Kinder | – |
| `List<ContentHash> pathTo(ContentHash nodeId)` | Liefert den Pfad von der Wurzel zum Knoten. | `nodeId`: Zielknoten | Knoten-IDs ab der Wurzel | – |
| `Optional<ContentHash> chapter(String chapter)` | Liefert den Knoten eines Kapitelanfangs. | `chapter`: Kapitelname | Knoten, falls betreten | – |
| `Map<String, ContentHash> endings()` | Liefert alle erreichten Endings. | – | Ending-ID → Knoten (unveränderlich) | – |
| `Map<String, Object> state(ContentHash nodeId)` | Liefert den Zustand eines Knotens. | `nodeId`: Knoten | dekodierter Zustand | – |
| `TimelineNode.ChoiceEdge edge(ContentHash nodeId)` | Liefert die Kante, über die ein Knoten erreicht wurde. | `nodeId`: Knoten | Choice-Kante | – |
| `int branchCount()` | Zählt die Blätter (Ast-Enden) des Verlaufs. | – | Anzahl Äste | – |
| `MerkleTimelineDag dag()` | Liefert den zugrunde liegenden DAG. | – | DAG | – |

## `ChapterRegistry`

```text
class ChapterRegistry
```

Manages Chapter Select definitions and persistent chapter unlock progression backed by `PersistentAccess`. Unlock flags are stored under `"chapter.unlocked.<chapterId>"` so they persist automatically across save files via `PersistentState`. Thread-safe across script runtime and Chapter Select UI threads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_PREFIX` | `String` | `"chapter.unlocked."` | Persistent property key prefix used for chapter unlock flags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterRegistry(PersistentAccess persistentAccess)` | Creates a `ChapterRegistry` backed by the specified persistent store. | `persistentAccess`: cross-save persistent storage implementation (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(ChapterRegistry.ChapterDef chapter)` | Registers or updates a chapter definition. | `chapter`: chapter definition to register (must not be `null`) | – | – |
| `boolean unlock(String chapterId)` | Unlocks a chapter in `PersistentAccess`. | `chapterId`: chapter identifier | `true` if newly unlocked, `false` if already unlocked or invalid | – |
| `boolean isUnlocked(String chapterId)` | Returns whether the given chapter is unlocked in `PersistentAccess`. | `chapterId`: chapter identifier | `true` if unlocked | – |
| `Optional<ChapterRegistry.ChapterDef> findById(String chapterId)` | Looks up a registered chapter definition by identifier. | `chapterId`: chapter identifier | matching `ChapterDef`, or `Optional#empty()` if not registered | – |
| `List<ChapterRegistry.ChapterDef> listAll()` | Returns an unmodifiable list of all registered chapters sorted ascending by `orderIndex`. | – | sorted list of all registered chapters | – |
| `List<ChapterRegistry.ChapterDef> listUnlocked()` | Returns an unmodifiable list of all unlocked registered chapters sorted ascending by `orderIndex`. | – | sorted list of unlocked chapters | – |
| `double getCompletionPercent()` | Computes chapter unlock completion percentage in the range `[0.0, 100.0]`. | – | completion percentage, or `0.0` if no chapters are registered | – |
| `int getUnlockedCount()` | Counts how many registered chapters are currently unlocked. | – | unlocked chapter count | – |
| `int getTotalCount()` | Returns the total number of registered chapters. | – | registered chapter count | – |

## `ChapterRegistry.ChapterDef`

```text
static final record ChapterRegistry.ChapterDef
```

Immutable definition of a selectable story chapter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique chapter identifier (non-null, non-blank) |
| `title` | `String` | display title shown in Chapter Select UI |
| `startLabel` | `String` | script label jumped to when starting this chapter (non-null, non-blank) |
| `orderIndex` | `int` | sort index determining chapter display order |
| `thumbnailPath` | `String` | relative asset path to the chapter preview thumbnail |
| `description` | `String` | summary text shown in Chapter Select UI |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterDef(String id, String title, String startLabel, int orderIndex, String thumbnailPath, String description)` | Validates and normalizes chapter metadata fields. | `id`<br>`title`<br>`startLabel`<br>`orderIndex`<br>`thumbnailPath`<br>`description` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String startLabel()` | – | – | – | – |
| `int orderIndex()` | – | – | – | – |
| `String thumbnailPath()` | – | – | – | – |
| `String description()` | – | – | – | – |

## `CloudDeltaPackNegotiator`

```text
final class CloudDeltaPackNegotiator
```

One round trip timeline negotiation: the client sends a bloom filter of the nodes it has, the server answers with all others (`#2332`). With 64 bits per entry a node is practically never taken for present by mistake. The transport is up to the caller.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] request(Collection<ContentHash> present)` | Client side request. | `present`: node ids the client has | filter bytes | – |
| `static List<TimelineNode> respond(MerkleTimelineDag server, byte[] filter)` | Server side answer. | `server`: timeline on the server<br>`filter`: request of the client | nodes to send, parents before children | – |

## `CloudQuotaBudgeter`

```text
final class CloudQuotaBudgeter
```

Shrinks the oldest thumbnails before a cloud quota overflows (`#2275`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THRESHOLD` | `double` | `0.9` | Share of the quota at which shrinking starts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<byte[]> fit(List<byte[]> thumbnails, long otherBytes, long quotaBytes)` | Halves old thumbnails until the total is below the threshold or nothing can shrink further. | `thumbnails`: PNG bytes, oldest first; the newest one is never touched<br>`otherBytes`: bytes used by everything else, including the pending upload<br>`quotaBytes`: cloud limit | thumbnails in the same order | `IOException`: if a thumbnail cannot be read or written |

## `CloudSyncChaosProxy`

```text
final class CloudSyncChaosProxy implements MerkleSyncClient.CloudEndpoint
```

Cloud endpoint that injects faults for resilience tests (`#2337`): latency spikes, 503 before or after the request took effect, truncated bytes and a late second delivery of an older commit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudSyncChaosProxy(MerkleSyncClient.CloudEndpoint target, Random random, double faultRate)` | Wraps an endpoint. | `target`: real endpoint<br>`random`: fault source<br>`faultRate`: probability per call, 0 to 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ContentHash> root(String saveName)` | – | `saveName` | – | – |
| `Set<ContentHash> missing(List<ContentHash> hashes)` | – | `hashes` | – | – |
| `void putChunk(ContentHash hash, byte[] data)` | – | `hash`<br>`data` | – | – |
| `void putDelta(ContentHash hash, ContentHash base, byte[] delta)` | – | `hash`<br>`base`<br>`delta` | – | – |
| `void commit(MerkleSyncClient.Manifest manifest)` | – | `manifest` | – | – |
| `long injectedLatencyMillis()` | Sum of the simulated latency spikes; nothing actually sleeps. | – | milliseconds | – |

## `CloudSyncConflictSimulatorCli`

```text
final class CloudSyncConflictSimulatorCli
```

Random offline edit histories on up to five devices, synced in random order; every round has to converge and keep the counter total (`#2361`). Command line: `[rounds] [seed]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean converges(long seed)` | Runs one random history. | `seed`: seed | `true` if all devices ended bit-identical with the right total | – |
| `static int run(String[] args, PrintStream out)` | Command line without `System.exit`. | `args`: rounds and seed, both optional<br>`out`: report | 0 if every round converged, else 1 | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `CloudSyncManifest`

```text
final class CloudSyncManifest
```

Deterministic cross-platform cloud save manifest generator and verifier for Steam Cloud / multi-device synchronization (`#0530`). Stores strictly normalized relative Unix paths (`/`), UTF-8 JSON with LF newlines, SHA-256 digests, and UTC ISO-8601 timestamps so saves authored on macOS, Windows, and Linux exchange bit-cleanly.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA_VERSION` | `int` | `1` | Schema version written to generated manifest documents. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalizeRelativePath(String rawPath)` | Normalizes an OS-specific path fragment into a safe canonical Unix relative path without leading slashes, Windows drive letters, or `..` traversal segments. | `rawPath`: raw path string (must not be `null` or blank) | canonical relative Unix path (e.g. `"slot_1.ksav"` or `"auto/auto_1.ksav"`) | – |
| `static CloudSyncManifest.ManifestDocument buildFromDirectory(Path savesDir, String engineVersion)` | Scans `savesDir` deterministically and constructs a cross-device `ManifestDocument`. | `savesDir`: saves root directory (must not be `null`)<br>`engineVersion`: engine version string recorded inside the manifest | deterministic `ManifestDocument` | `IOException`: if reading save files fails |
| `static String toCanonicalJson(CloudSyncManifest.ManifestDocument manifest)` | Serializes `manifest` as canonical UTF-8 JSON using LF newlines only. | `manifest`: manifest document (must not be `null`) | canonical UTF-8 JSON string | – |
| `static CloudSyncManifest.ManifestDocument fromJson(String json)` | Parses a UTF-8 JSON manifest document. | `json`: JSON string (must not be `null`) | parsed `ManifestDocument` | – |
| `static Path resolvePortablePath(Path targetSavesRoot, String manifestRelativePath)` | Resolves a manifest relative path safely against a host OS saves root directory. | `targetSavesRoot`: target host OS directory<br>`manifestRelativePath`: normalized relative manifest path | normalized child `Path` inside `targetSavesRoot` | – |
| `static CloudSyncManifest.VerificationResult verifyDirectory(Path savesDir, CloudSyncManifest.ManifestDocument manifest)` | Verifies all files listed in `manifest` exist under `savesDir` with matching byte counts and SHA-256 digests. | `savesDir`: target saves directory<br>`manifest`: manifest to verify against | `VerificationResult` detailing missing or corrupted files | `IOException`: if file reading fails |

## `CloudSyncManifest.ManifestDocument`

```text
static final record CloudSyncManifest.ManifestDocument
```

Root UTF-8 JSON manifest describing a complete save directory snapshot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `schemaVersion` | `int` | manifest schema version (`SCHEMA_VERSION`) |
| `generatedUtcIso8601` | `String` | UTC ISO-8601 generation timestamp |
| `engineVersion` | `String` | engine version string recorded at export time |
| `entries` | `List<CloudSyncManifest.SaveFileEntry>` | immutable path-sorted list of `SaveFileEntry` records |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ManifestDocument(int schemaVersion, String generatedUtcIso8601, String engineVersion, List<CloudSyncManifest.SaveFileEntry> entries)` | Enforces non-null fields and deterministic ordering. | `schemaVersion`<br>`generatedUtcIso8601`<br>`engineVersion`<br>`entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int schemaVersion()` | – | – | – | – |
| `String generatedUtcIso8601()` | – | – | – | – |
| `String engineVersion()` | – | – | – | – |
| `List<CloudSyncManifest.SaveFileEntry> entries()` | – | – | – | – |

## `CloudSyncManifest.SaveFileEntry`

```text
static final record CloudSyncManifest.SaveFileEntry
```

Deterministic cloud-sync entry describing a single save or metadata artifact.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `relativePath` | `String` | normalized Unix relative path without traversal segments |
| `byteSize` | `long` | file byte length (`>= 0`) |
| `sha256Hex` | `String` | lowercase 64-character SHA-256 hex digest |
| `modifiedUtcIso8601` | `String` | UTC ISO-8601 timestamp string |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveFileEntry(String relativePath, long byteSize, String sha256Hex, String modifiedUtcIso8601)` | Validates normalized relative path and non-negative metadata. | `relativePath`<br>`byteSize`<br>`sha256Hex`<br>`modifiedUtcIso8601` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String relativePath()` | – | – | – | – |
| `long byteSize()` | – | – | – | – |
| `String sha256Hex()` | – | – | – | – |
| `String modifiedUtcIso8601()` | – | – | – | – |

## `CloudSyncManifest.VerificationResult`

```text
static final record CloudSyncManifest.VerificationResult
```

Verification summary comparing an on-disk saves directory against a `ManifestDocument`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `valid` | `boolean` | `true` when all manifest entries exist and match SHA-256 digests |
| `missingPaths` | `List<String>` | relative paths listed in manifest but absent on disk |
| `corruptedPaths` | `List<String>` | relative paths present on disk with mismatched byte size or SHA-256 digest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerificationResult(boolean valid, List<String> missingPaths, List<String> corruptedPaths)` | Normalizes null lists to immutable empty lists. | `valid`<br>`missingPaths`<br>`corruptedPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean valid()` | – | – | – | – |
| `List<String> missingPaths()` | – | – | – | – |
| `List<String> corruptedPaths()` | – | – | – | – |

## `CloudSyncManifestLog`

```text
final class CloudSyncManifestLog
```

Sync-Index für Save-Slots und Timeline-Äste mit signierten Lösch-Markierungen (`#2237`). Jeder Eintrag trägt eine monoton steigende Revision. Ein Löschen erzeugt einen `TombstoneEntry` mit der gelöschten Revision, Löschzeitpunkt, Ablaufzeit (TTL) und einer HMAC-SHA256-Signatur über alle Felder. Beim Abgleich gilt je ID: höhere Revision gewinnt; ein Eintrag ist nur dann sichtbar, wenn seine Revision größer als die gelöschte Revision eines gültigen Tombstones ist. Ein veralteter Eintrag eines Geräts, das während des Löschens offline war, kann den Slot daher nicht wiederbeleben ("Zombie-Save"); ein nach dem Löschen neu angelegter Slot (höhere Revision) dagegen schon. Tombstones mit ungültiger Signatur werden verworfen; abgelaufene Tombstones werden per `purgeExpired()` entfernt. Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudSyncManifestLog(String deviceId, byte[] signingKey, Duration ttl, LongSupplier clock)` | Erzeugt einen leeren Sync-Index. | `deviceId`: eigenes Gerät<br>`signingKey`: gemeinsamer HMAC-Schlüssel aller Geräte eines Kontos (mindestens 16 Byte)<br>`ttl`: Lebensdauer von Tombstones<br>`clock`: Zeitquelle in Millisekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CloudSyncManifestLog.CatalogEntry put(String id, CloudSyncManifestLog.EntryKind kind, String contentHashHex)` | Legt einen Eintrag an oder aktualisiert ihn (neue Revision, schlägt auch einen vorhandenen Tombstone). | `id`: ID<br>`kind`: Art<br>`contentHashHex`: Inhaltsadresse | neuer Eintrag | – |
| `Optional<CloudSyncManifestLog.TombstoneEntry> delete(String id)` | Löscht einen Eintrag und protokolliert einen signierten Tombstone. | `id`: ID | Tombstone, falls der Eintrag existierte | – |
| `List<CloudSyncManifestLog.CatalogEntry> catalog()` | Sichtbarer Katalog (lebende Einträge, sortiert nach ID). | – | Einträge | – |
| `boolean contains(String id)` | Prüft, ob eine ID im Katalog sichtbar ist. | `id`: ID | `true`, wenn lebend | – |
| `List<CloudSyncManifestLog.TombstoneEntry> tombstones()` | Aktuelle Tombstones (sortiert nach ID). | – | Tombstones | – |
| `boolean verify(CloudSyncManifestLog.TombstoneEntry tomb)` | Prüft die Signatur eines Tombstones mit dem eigenen Schlüssel. | `tomb`: Tombstone | `true`, wenn gültig signiert | – |
| `CloudSyncManifestLog.Snapshot snapshot()` | Exportiert den Sync-Index. | – | Schnappschuss | – |
| `CloudSyncManifestLog.SyncResult mergeFrom(CloudSyncManifestLog.Snapshot remote)` | Übernimmt den Stand eines anderen Index (Pull). | `remote`: entfernter Schnappschuss | Abgleichsstatistik | – |
| `CloudSyncManifestLog.SyncResult syncWith(CloudSyncManifestLog other)` | Bidirektionaler Abgleich (z. B. Gerät ↔ Cloud nach Reconnect). | `other`: Gegenstelle | Statistik der Übernahme in diesen Index | – |
| `int purgeExpired()` | Entfernt abgelaufene Tombstones. | – | Anzahl entfernter Tombstones | – |
| `String toJson()` | Serialisiert den Sync-Index als JSON. | – | JSON | – |
| `static CloudSyncManifestLog.Snapshot snapshotFromJson(String json)` | Liest einen JSON-Schnappschuss. | `json`: JSON aus `toJson()` | Schnappschuss | – |

## `CloudSyncManifestLog.CatalogEntry`

```text
static final record CloudSyncManifestLog.CatalogEntry
```

Lebender Katalogeintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Slot- oder Ast-ID |
| `kind` | `CloudSyncManifestLog.EntryKind` | Art |
| `revision` | `long` | Revision (`>= 1`) |
| `contentHashHex` | `String` | Inhaltsadresse des Saves |
| `modifiedMillis` | `long` | Änderungszeitpunkt |
| `deviceId` | `String` | schreibendes Gerät |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CatalogEntry(String id, CloudSyncManifestLog.EntryKind kind, long revision, String contentHashHex, long modifiedMillis, String deviceId)` | Validiert den Eintrag. | `id`: ID<br>`kind`: Art<br>`revision`: Revision<br>`contentHashHex`: Inhaltsadresse<br>`modifiedMillis`: Zeitpunkt<br>`deviceId`: Gerät | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `CloudSyncManifestLog.EntryKind kind()` | – | – | – | – |
| `long revision()` | – | – | – | – |
| `String contentHashHex()` | – | – | – | – |
| `long modifiedMillis()` | – | – | – | – |
| `String deviceId()` | – | – | – | – |

## `CloudSyncManifestLog.EntryKind`

```text
static final enum CloudSyncManifestLog.EntryKind
```

Art des synchronisierten Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SLOT` | Save-Slot. |
| `BRANCH` | Timeline-Ast. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CloudSyncManifestLog.EntryKind[] values()` | – | – | – | – |
| `static CloudSyncManifestLog.EntryKind valueOf(String name)` | – | `name` | – | – |

## `CloudSyncManifestLog.Snapshot`

```text
static final record CloudSyncManifestLog.Snapshot
```

Übertragbarer Zustand des Sync-Index.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<CloudSyncManifestLog.CatalogEntry>` | lebende Einträge |
| `tombstones` | `List<CloudSyncManifestLog.TombstoneEntry>` | Lösch-Markierungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(List<CloudSyncManifestLog.CatalogEntry> entries, List<CloudSyncManifestLog.TombstoneEntry> tombstones)` | Kopiert die Listen. | `entries`: Einträge<br>`tombstones`: Tombstones | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<CloudSyncManifestLog.CatalogEntry> entries()` | – | – | – | – |
| `List<CloudSyncManifestLog.TombstoneEntry> tombstones()` | – | – | – | – |

## `CloudSyncManifestLog.SyncResult`

```text
static final record CloudSyncManifestLog.SyncResult
```

Ergebnis eines Abgleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `adoptedEntries` | `int` | übernommene Einträge |
| `adoptedTombstones` | `int` | übernommene Tombstones |
| `suppressedEntries` | `int` | durch Tombstones unterdrückte (veraltete) Einträge |
| `rejectedTombstones` | `int` | wegen ungültiger Signatur oder Ablauf verworfene Tombstones |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyncResult(int adoptedEntries, int adoptedTombstones, int suppressedEntries, int rejectedTombstones)` | – | `adoptedEntries`<br>`adoptedTombstones`<br>`suppressedEntries`<br>`rejectedTombstones` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int adoptedEntries()` | – | – | – | – |
| `int adoptedTombstones()` | – | – | – | – |
| `int suppressedEntries()` | – | – | – | – |
| `int rejectedTombstones()` | – | – | – | – |

## `CloudSyncManifestLog.TombstoneEntry`

```text
static final record CloudSyncManifestLog.TombstoneEntry
```

Signierte Lösch-Markierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | gelöschte ID |
| `kind` | `CloudSyncManifestLog.EntryKind` | Art |
| `deletedRevision` | `long` | höchste gelöschte Revision |
| `deletedAtMillis` | `long` | Löschzeitpunkt |
| `expiresAtMillis` | `long` | Ablaufzeitpunkt (TTL) |
| `deviceId` | `String` | löschendes Gerät |
| `signatureHex` | `String` | HMAC-SHA256 über alle übrigen Felder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TombstoneEntry(String id, CloudSyncManifestLog.EntryKind kind, long deletedRevision, long deletedAtMillis, long expiresAtMillis, String deviceId, String signatureHex)` | Validiert die Markierung. | `id`: ID<br>`kind`: Art<br>`deletedRevision`: Revision<br>`deletedAtMillis`: Löschzeitpunkt<br>`expiresAtMillis`: Ablaufzeitpunkt<br>`deviceId`: Gerät<br>`signatureHex`: Signatur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] signedBytes()` | Kanonische, signierte Bytes. | – | UTF-8-Bytes aller Felder außer der Signatur | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `CloudSyncManifestLog.EntryKind kind()` | – | – | – | – |
| `long deletedRevision()` | – | – | – | – |
| `long deletedAtMillis()` | – | – | – | – |
| `long expiresAtMillis()` | – | – | – | – |
| `String deviceId()` | – | – | – | – |
| `String signatureHex()` | – | – | – | – |

## `CodexGlossaryManager`

```text
class CodexGlossaryManager
```

Manages in-game Codex / Glossary entries and their persistent unlock status backed by `PersistentAccess`. Unlock flags are stored under `"codex.unlocked.<entryId>"` so they persist automatically across save slots via `PersistentState`. Thread-safe across script runtime and Codex UI threads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_PREFIX` | `String` | `"codex.unlocked."` | Persistent property key prefix used for codex entry unlock flags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexGlossaryManager(PersistentAccess persistentAccess)` | Creates a `CodexGlossaryManager` backed by the specified persistent store. | `persistentAccess`: cross-save persistent storage implementation (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(CodexGlossaryManager.CodexEntry entry)` | Registers or updates a codex entry in declaration order. | `entry`: codex entry definition to register (must not be `null`) | – | – |
| `boolean unlock(String entryId)` | Unlocks a codex entry in `PersistentAccess`. | `entryId`: codex entry identifier | `true` if newly unlocked, `false` if already unlocked or invalid | – |
| `boolean isUnlocked(String entryId)` | Returns whether the given codex entry is unlocked in `PersistentAccess`. | `entryId`: codex entry identifier | `true` if unlocked | – |
| `Optional<CodexGlossaryManager.CodexEntry> findById(String entryId)` | Looks up a registered codex entry by identifier. | `entryId`: codex entry identifier | matching `CodexEntry`, or `Optional#empty()` if not registered | – |
| `List<CodexGlossaryManager.CodexEntry> listByCategory(String category, boolean onlyUnlocked)` | Lists registered codex entries belonging to `category` (case-insensitive match) in registration order. | `category`: category name to match (must not be `null`)<br>`onlyUnlocked`: when `true`, restricts results to unlocked entries | unmodifiable list of matching `CodexEntry` items | – |
| `List<CodexGlossaryManager.CodexEntry> search(String query, boolean onlyUnlocked)` | Searches registered codex entries case-insensitively across ID, title, category, summary, and full text. | `query`: search query string (must not be `null`; blank matches all entries)<br>`onlyUnlocked`: when `true`, restricts results to unlocked entries | unmodifiable list of matching `CodexEntry` items in registration order | – |
| `double getUnlockProgressPercent()` | Computes codex unlock progress percentage in the range `[0.0, 100.0]`. | – | unlock percentage, or `0.0` if no entries are registered | – |
| `List<CodexGlossaryManager.CodexEntry> listAll()` | Returns an unmodifiable list of all registered codex entries in registration order. | – | all registered entries | – |
| `List<String> listCategories()` | Returns an unmodifiable list of distinct categories in order of first registration. | – | distinct category names | – |
| `int getUnlockedCount()` | Counts how many registered codex entries are currently unlocked. | – | unlocked entry count | – |
| `int getTotalCount()` | Returns the total number of registered codex entries. | – | registered entry count | – |

## `CodexGlossaryManager.CodexEntry`

```text
static final record CodexGlossaryManager.CodexEntry
```

Immutable definition of an encyclopedia / glossary entry.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique codex entry identifier (non-null, non-blank) |
| `title` | `String` | display title shown in the codex browser |
| `category` | `String` | grouping category (e.g., `"Characters"`, `"Lore"`, `"Locations"`) |
| `summary` | `String` | short teaser or tooltip description |
| `fullText` | `String` | complete lore/glossary article body |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexEntry(String id, String title, String category, String summary, String fullText)` | Validates and normalizes codex entry metadata fields. | `id`<br>`title`<br>`category`<br>`summary`<br>`fullText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `String fullText()` | – | – | – | – |

## `ColumnarTimeSeriesSegment`

```text
final class ColumnarTimeSeriesSegment
```

One column of samples as delta-of-delta varints, deflated (`#2335`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SAMPLES` | `int` | `16777216` | Largest number of samples a segment may claim. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(long[] values)` | Compresses a column. | `values`: samples | segment | – |
| `static long[] decode(byte[] segment)` | Restores a column. | `segment`: output of `encode` | samples | – |

## `CommonAncestorFinder`

```text
final class CommonAncestorFinder
```

Exakte LCA-Suche per Binary Lifting im Save-DAG (`#2235`). Beim Aufbau wird über den `MerkleTimelineDag` ein Spannbaum gelegt: Jeder Knoten erhält als Primär-Elternteil den Elternknoten mit der höchsten DAG-Generation (bei Gleichstand den ersten). Darauf werden Jump-Pointer-Tabellen `up[k][i]` (2 k -ter Primär-Vorfahr) vorberechnet; eine Baum-LCA-Anfrage benötigt `O(log N)` Sprünge auf `int`-Arrays. Merge-Knoten. Die Vorfahrenmenge eines Knotens `x` ist die Vereinigung der Primär-Wurzelpfade `P(v)` aller Knoten `v` aus der Stützmenge `S(x)`: `x` selbst plus die Neben-Eltern aller Merge-Knoten unter den Vorfahren von `x`. `S(x)` wird über vorberechnete Zeiger „nächster Merge-Knoten auf dem Primärpfad" gesammelt, ohne die Ketten dazwischen zu durchlaufen. Die gemeinsamen Vorfahren von `a` und `b` sind dann die Vereinigung der Pfade `P(treeLca(u, v))` für `u ∈ S(a)`, `v ∈ S(b)`; da die Generation entlang eines Primärpfads streng fällt, ist der jüngste gemeinsame Vorfahr exakt der Kandidat `treeLca(u, v)` mit höchster Generation (Gleichstand: kleinster Hash). Das Ergebnis ist damit identisch mit `MerkleTimelineDag#lowestCommonAncestor` — auch bei Merges und Criss-Cross-Historien. Paare, deren Generationsschranke `min(gen u, gen v)` das bisher beste Ergebnis nicht mehr erreichen kann, werden übersprungen (bidirektionale Suche, absteigend nach Generation). Aufwand je Anfrage `O(m + |S(a)|·|S(b)|·log N)` mit `m` = erreichbare Merge-Knoten; ohne Merges `O(log N)`. Die Tabellen sind ein unveränderlicher Schnappschuss; nach neuen Commits wird per `build` neu aufgebaut. Instanzen sind threadsicher lesbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CommonAncestorFinder build(MerkleTimelineDag dag)` | Baut die Jump-Pointer-Tabellen für den aktuellen Stand eines DAGs. | `dag`: Quell-DAG | LCA-Index | – |
| `int size()` | Anzahl indizierter Knoten. | – | Knotenzahl | – |
| `int mergeCount()` | Anzahl der Merge-Knoten (mehr als ein verschiedener Elternteil) im Schnappschuss. | – | Merge-Knoten | – |
| `int depth(ContentHash node)` | Tiefe eines Knotens im Primär-Spannbaum (Wurzel = 0). | `node`: Knoten-ID | Tiefe | – |
| `Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b)` | Ermittelt den jüngsten gemeinsamen Vorfahren zweier Knoten: den gemeinsamen Vorfahren mit der höchsten Generation, bei Gleichstand (Criss-Cross-Merges) den mit dem kleinsten Hash — exakt wie `MerkleTimelineDag#lowestCommonAncestor`, aber über Binary Lifting. | `a`: erster Knoten<br>`b`: zweiter Knoten | LCA, oder leer, wenn die Knoten keine gemeinsame Historie haben | – |

## `CommunityChallengeSeedBox`

```text
final class CommunityChallengeSeedBox
```

Challenge code that carries seed and initial values, so that two players start from the bit identical state (`#2374`). The code ends with a short checksum against typing errors.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String code(long seed, Map<String, ?> rules)` | Builds the code. | `seed`: random seed of the run<br>`rules`: initial values and rules | code in URL safe Base64 | – |
| `static Map<String, Object> open(String code)` | Initial state of a challenge. | `code`: challenge code | values including `seed` | `IllegalArgumentException`: if the code is damaged |

## `ComputedSignal`

```text
final class ComputedSignal extends SignalNode
```

Abgeleitetes Signal (`#1824`), dessen Wert eine reine Funktion seiner Abhängigkeiten ist. Es wird nur neu berechnet, wenn sich mindestens eine Abhängigkeit tatsächlich geändert hat, und propagiert nur weiter, wenn sich sein eigener Wert ändert (Early Cutoff). Die Eingaben liegen in einem vorab allokierten Array.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long recomputeCount()` | Liefert, wie oft der Knoten seit der Erzeugung neu berechnet wurde. | – | Anzahl Neuberechnungen | – |
| `int dependencyCount()` | Liefert die Anzahl der Abhängigkeiten. | – | Anzahl | – |

## `ComputedSignal.Computation`

```text
static interface ComputedSignal.Computation
```

Allokationsfreie Berechnungsfunktion.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double compute(double[] inputs)` | Berechnet den Wert. | `inputs`: aktuelle Werte der Abhängigkeiten in Deklarationsreihenfolge (nicht speichern) | neuer Wert | – |

## `ConfigurableRetentionPolicy`

```text
final record ConfigurableRetentionPolicy
```

Decides which saves to clean up (`#2389`). Pinned slots and the newest save of each active branch are never chosen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxAutoSaves` | `int` | auto saves kept in total |
| `trashLife` | `Duration` | how long trashed saves are kept |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConfigurableRetentionPolicy(int maxAutoSaves, Duration trashLife)` | – | `maxAutoSaves`<br>`trashLife` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> expired(List<ConfigurableRetentionPolicy.Slot> slots, Instant now)` | Selects the slots to delete. | `slots`: all slots<br>`now`: current time | ids to delete | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxAutoSaves()` | – | – | – | – |
| `Duration trashLife()` | – | – | – | – |

## `ConfigurableRetentionPolicy.Slot`

```text
static final record ConfigurableRetentionPolicy.Slot
```

What the policy needs to know about a slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | slot id |
| `auto` | `boolean` | automatic save |
| `pinned` | `boolean` | pinned by the player, for example an ending anchor |
| `activeBranch` | `String` | branch the player can still continue, or `null` |
| `savedAt` | `Instant` | time of saving |
| `trashedAt` | `Instant` | time it was moved to the bin, or `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slot(String id, boolean auto, boolean pinned, String activeBranch, Instant savedAt, Instant trashedAt)` | – | `id`<br>`auto`<br>`pinned`<br>`activeBranch`<br>`savedAt`<br>`trashedAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `boolean auto()` | – | – | – | – |
| `boolean pinned()` | – | – | – | – |
| `String activeBranch()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |
| `Instant trashedAt()` | – | – | – | – |

## `ConflictQuarantineStore`

```text
final class ConflictQuarantineStore
```

Quarantäne für unauflösbare Story-Divergenzen (`#2239`). `mergeOrQuarantine` führt zwei Timeline-Köpfe mit den Regeln der `FieldMergePolicyRegistry` zusammen. Bleibt dabei ein `FieldMergePolicy#PROMPT_USER`-Konflikt offen, wird kein Merge-Knoten geschrieben; stattdessen werden beide Spielstände unverändert als nebeneinander auswählbare Konflikt-Äste (mit Gerät, Zeitstempel und Kapitelname) isoliert. Auch nach `resolve` bleiben beide Äste im Archiv erhalten; `pinnedNodes()` liefert ihre Köpfe als Zusatzwurzeln für den `TimelineGarbageCollector`, sodass kein Spielstand still verworfen wird. Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConflictQuarantineStore(MerkleTimelineDag dag, FieldMergePolicyRegistry policies)` | Erzeugt einen Store. | `dag`: DAG mit beiden Historien<br>`policies`: Konfliktregeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ConflictQuarantineStore.Outcome mergeOrQuarantine(ConflictQuarantineStore.SaveVariant local, ConflictQuarantineStore.SaveVariant remote)` | Führt zwei Spielstände zusammen oder isoliert sie bei `PROMPT_USER`-Konflikten. | `local`: lokaler Spielstand<br>`remote`: entfernter Spielstand | Ergebnis | – |
| `List<ConflictQuarantineStore.ConflictCase> pending()` | Offene Konflikte in Anlegereihenfolge. | – | offene Fälle | – |
| `List<ConflictQuarantineStore.ConflictCase> all()` | Alle Konflikte (offen und entschieden). | – | Fälle | – |
| `ConflictQuarantineStore.ConflictBranch resolve(String conflictId, String branchId)` | Nutzerentscheidung: wählt einen Ast als weiterzuspielenden Kopf. Der andere Ast bleibt archiviert. | `conflictId`: Konflikt<br>`branchId`: gewählter Ast | gewählter Ast | – |
| `Set<ContentHash> pinnedNodes()` | Köpfe aller Konflikt-Äste (offen und archiviert) als GC-Wurzeln. | – | Knoten-IDs | – |

## `ConflictQuarantineStore.ConflictBranch`

```text
static final record ConflictQuarantineStore.ConflictBranch
```

Auswählbarer Konflikt-Ast.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `branchId` | `String` | Ast-ID (Hex des Kopfes) |
| `variant` | `ConflictQuarantineStore.SaveVariant` | Spielstand-Metadaten |
| `state` | `Map<String, Object>` | vollständiger Zustand des Spielstands |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConflictBranch(String branchId, ConflictQuarantineStore.SaveVariant variant, Map<String, Object> state)` | Kopiert den Zustand. | `branchId`: Ast-ID<br>`variant`: Variante<br>`state`: Zustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Anzeigetext für die Auswahl, z. B. `"Kapitel 3: Der Wald · 2026-12-01T10:00:00Z · handy"`. | – | Beschriftung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String branchId()` | – | – | – | – |
| `ConflictQuarantineStore.SaveVariant variant()` | – | – | – | – |
| `Map<String, Object> state()` | – | – | – | – |

## `ConflictQuarantineStore.ConflictCase`

```text
static final record ConflictQuarantineStore.ConflictCase
```

Eine isolierte Divergenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `conflictId` | `String` | ID |
| `base` | `Optional<ContentHash>` | gemeinsamer Vorfahr |
| `fields` | `List<String>` | unaufgelöste Felder |
| `branches` | `List<ConflictQuarantineStore.ConflictBranch>` | Konflikt-Äste, sortiert nach Zeitstempel |
| `chosenBranchId` | `Optional<String>` | gewählter Ast, solange offen leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConflictCase(String conflictId, Optional<ContentHash> base, List<String> fields, List<ConflictQuarantineStore.ConflictBranch> branches, Optional<String> chosenBranchId)` | Kopiert die Listen. | `conflictId`: ID<br>`base`: Basis<br>`fields`: Felder<br>`branches`: Äste<br>`chosenBranchId`: gewählter Ast | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String conflictId()` | – | – | – | – |
| `Optional<ContentHash> base()` | – | – | – | – |
| `List<String> fields()` | – | – | – | – |
| `List<ConflictQuarantineStore.ConflictBranch> branches()` | – | – | – | – |
| `Optional<String> chosenBranchId()` | – | – | – | – |

## `ConflictQuarantineStore.Outcome`

```text
static final record ConflictQuarantineStore.Outcome
```

Ergebnis von `mergeOrQuarantine`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `head` | `Optional<ContentHash>` | neuer Kopf bei automatischem Merge, leer bei Quarantäne |
| `merge` | `Optional<FieldMergePolicyRegistry.PolicyMerge>` | Policy-Merge-Ergebnis, leer bei Fast-Forward |
| `conflict` | `Optional<ConflictQuarantineStore.ConflictCase>` | isolierte Divergenz, leer bei automatischem Merge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Outcome(Optional<ContentHash> head, Optional<FieldMergePolicyRegistry.PolicyMerge> merge, Optional<ConflictQuarantineStore.ConflictCase> conflict)` | – | `head`<br>`merge`<br>`conflict` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean quarantined()` | Ob die Divergenz isoliert wurde. | – | `true` bei Quarantäne | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Optional<ContentHash> head()` | – | – | – | – |
| `Optional<FieldMergePolicyRegistry.PolicyMerge> merge()` | – | – | – | – |
| `Optional<ConflictQuarantineStore.ConflictCase> conflict()` | – | – | – | – |

## `ConflictQuarantineStore.SaveVariant`

```text
static final record ConflictQuarantineStore.SaveVariant
```

Ein konkurrierender Spielstand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deviceId` | `String` | Gerät |
| `head` | `ContentHash` | Timeline-Kopf im DAG |
| `clock` | `VectorClock` | Vektoruhr |
| `savedAt` | `Instant` | Speicherzeitpunkt |
| `chapterName` | `String` | Kapitelname zum Anzeigen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveVariant(String deviceId, ContentHash head, VectorClock clock, Instant savedAt, String chapterName)` | Validiert die Variante. | `deviceId`: Gerät<br>`head`: Kopf<br>`clock`: Uhr<br>`savedAt`: Zeitpunkt<br>`chapterName`: Kapitel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String deviceId()` | – | – | – | – |
| `ContentHash head()` | – | – | – | – |
| `VectorClock clock()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |
| `String chapterName()` | – | – | – | – |

## `ContentHash`

```text
final class ContentHash implements Comparable<ContentHash>
```

Unveränderliche 32-Byte-`BLAKE3`-Inhaltsadresse für Payloads und Knoten des `MerkleTimelineDag` (`#2224`). Gleichheit ist Byte-Gleichheit; die natürliche Ordnung ist vorzeichenlos lexikografisch.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContentHash of(byte[] data)` | Hasht beliebige Daten mit `Blake3`. | `data`: Eingabedaten | Inhaltsadresse | – |
| `static ContentHash fromBytes(byte[] hashBytes)` | Übernimmt einen bereits berechneten 32-Byte-Hash (Kopie). | `hashBytes`: genau 32 Byte | Inhaltsadresse | – |
| `byte[] toBytes()` | Liefert eine Kopie der 32 Hash-Bytes. | – | Hash-Bytes | – |
| `String toHex()` | Liefert die Hex-Darstellung (64 Kleinbuchstaben-Zeichen). | – | Hex-String | – |
| `int compareTo(ContentHash other)` | – | `other` | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `CopyOnWriteListView`

```text
final class CopyOnWriteListView<E> extends AbstractList<E>
```

List whose snapshots stay unchanged (`#2256`): `takeSnapshot()` is constant time, the first mutation afterwards copies the backing list. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CopyOnWriteListView()` | Creates an empty list. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<E> takeSnapshot()` | Freezes the current content. | – | unmodifiable snapshot | – |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |
| `E set(int index, E element)` | – | `index`<br>`element` | – | – |
| `void add(int index, E element)` | – | `index`<br>`element` | – | – |
| `E remove(int index)` | – | `index` | – | – |

## `CopyOnWriteMapView`

```text
final class CopyOnWriteMapView<K, V> extends AbstractMap<K, V>
```

Map whose snapshots stay unchanged (`#2256`). Writing goes through `put`, `remove` and `clear`; the entry set is read-only. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CopyOnWriteMapView()` | Creates an empty map. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<K, V> takeSnapshot()` | Freezes the current content. | – | unmodifiable snapshot | – |
| `V get(Object key)` | – | `key` | – | – |
| `boolean containsKey(Object key)` | – | `key` | – | – |
| `V put(K key, V value)` | – | `key`<br>`value` | – | – |
| `V remove(Object key)` | – | `key` | – | – |
| `void clear()` | – | – | – | – |
| `Set<Map.Entry<K, V>> entrySet()` | – | – | – | – |

## `CorruptSaveHeaderException`

```text
class CorruptSaveHeaderException extends RuntimeException
```

Ungeprüfte Ausnahme für manipulierte oder beschädigte `KST2`-Container (Magic, Header-CRC32C, reservierte Bytes, Längen oder Payload-Prüfsumme) im `KStateV2Codec` (`#2222`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CorruptSaveHeaderException(String message)` | Erzeugt die Ausnahme mit Beschreibung. | `message`: Fehlerbeschreibung | – |

## `CowArena`

```text
final class CowArena
```

Copy-on-Write-Arena für große Byte- und Float-Puffer des Spielzustands (`#2229`). Ein `Buffer` besteht aus `{@value #PAGE_SIZE}`-Byte-Seiten mit atomarem Referenzzähler. `Buffer#snapshot()` teilt alle Seiten (nur die Seitentabelle wird kopiert); der erste Schreibzugriff auf eine geteilte Seite kopiert genau diese eine Seite. Fällt der Zähler einer Seite auf 0, wird sie vergiftet und freigegeben; jeder spätere Zugriff wirft `UseAfterFreeException`. Die Freigabe alter Versionen bei parallelen Lesern übernimmt der `EpochReclaimer` (`#2230`). Die Arena selbst ist threadsicher (Zähler); ein einzelner `Buffer` darf nur von einem Thread beschrieben werden, aber von beliebig vielen gelesen werden, solange er nicht freigegeben ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PAGE_SIZE` | `int` | `4096` | Seitengröße in Byte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CowArena()` | Erzeugt eine leere Arena. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CowArena.Buffer allocate(long byteLength)` | Legt einen mit Nullen gefüllten Byte-Puffer an. | `byteLength`: Länge in Byte | neuer Puffer (Referenzzähler aller Seiten = 1) | – |
| `CowArena.Buffer allocateFloats(int floatCount)` | Legt einen mit `0.0f` gefüllten Float-Puffer an. | `floatCount`: Anzahl Floats | neuer Puffer | – |
| `long livePages()` | Liefert die Anzahl lebender (nicht freigegebener) Seiten. | – | lebende Seiten | – |
| `long copiedBytes()` | Liefert die Summe aller durch Copy-on-Write kopierten Bytes. | – | kopierte Bytes | – |
| `long pageCopies()` | Liefert die Anzahl Copy-on-Write-Seitenkopien. | – | Seitenkopien | – |

## `CowArena.Buffer`

```text
final class CowArena.Buffer
```

Seitenbasierter Copy-on-Write-Puffer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long byteLength()` | Liefert die Länge in Byte. | – | Länge | – |
| `int pageCount()` | Liefert die Anzahl Seiten. | – | Seitenanzahl | – |
| `CowArena.Buffer snapshot()` | Erzeugt einen Snapshot, der alle Seiten teilt (O(Seitenanzahl), keine Datenkopie). | – | neuer Puffer mit geteilten Seiten | `UseAfterFreeException`: wenn dieser Puffer bereits freigegeben ist |
| `byte getByte(long index)` | Liest ein Byte. | `index`: Byte-Index | Wert | – |
| `void setByte(long index, byte value)` | Schreibt ein Byte (kopiert höchstens die betroffene Seite). | `index`: Byte-Index<br>`value`: Wert | – | – |
| `float getFloat(int floatIndex)` | Liest einen Float (Little Endian). | `floatIndex`: Float-Index | Wert | – |
| `void setFloat(int floatIndex, float value)` | Schreibt einen Float (kopiert höchstens die betroffene Seite). | `floatIndex`: Float-Index<br>`value`: Wert | – | – |
| `int sharedPages(CowArena.Buffer other)` | Zählt die Seiten, die dieser Puffer physisch mit einem anderen teilt. | `other`: anderer Puffer | Anzahl identischer Seiten | – |
| `boolean isAlive()` | Prüft, ob dieser Puffer noch gültig ist (nicht freigegeben, keine Seite vergiftet). | – | `true`, solange alle Zugriffe gültig sind | – |
| `void release()` | Gibt den Puffer frei (Referenzzähler aller Seiten −1). | – | – | `UseAfterFreeException`: bei doppelter Freigabe |

## `CowArena.UseAfterFreeException`

```text
static final class CowArena.UseAfterFreeException extends IllegalStateException
```

Ausnahme bei Zugriff auf eine bereits freigegebene Seite oder einen freigegebenen Puffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UseAfterFreeException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `CrossSaveCipher`

```text
final class CrossSaveCipher
```

AEAD-Cross-Save-Verschlüsselung mit `XChaCha20-Poly1305` und `HKDF-SHA256` (`#2226`). Umschlagformat (plattformunabhängig, Big-Endian-Längen): "KXS1" | u32 headerLength | header (Klartext-Metadaten) | 24-Byte-Nonce | Ciphertext | 16-Byte-Tag Magic, Länge und Klartext-Header bilden zusammen die Associated Data, die Nonce geht über die HChaCha20-Subkey-Ableitung ein. Damit scheitert jede Änderung an irgendeinem Byte des Umschlags deterministisch mit `AEADBadTagException`; auch strukturell ungültige Umschläge werden so gemeldet. Der Datenschlüssel wird per HKDF aus Master-Secret, Salt und dem Kontext `{@value #HKDF_INFO}` abgeleitet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HKDF_INFO` | `String` | `"KAGAYAKI/cross-save/v1"` | HKDF-Kontext-Info für Cross-Save-Schlüssel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrossSaveCipher(byte[] masterSecret, byte[] salt)` | Leitet den Datenschlüssel ab und nutzt `SecureRandom` für Nonces. | `masterSecret`: geräteübergreifendes Geheimnis (z. B. aus dem Konto)<br>`salt`: Salt (z. B. Profil-ID) | – |
| `CrossSaveCipher(byte[] masterSecret, byte[] salt, SecureRandom random)` | Leitet den Datenschlüssel ab. | `masterSecret`: geräteübergreifendes Geheimnis<br>`salt`: Salt<br>`random`: Nonce-Quelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] seal(byte[] header, byte[] payload)` | Versiegelt einen Payload mit zufälliger 24-Byte-Nonce. | `header`: Klartext-Metadaten (authentifiziert, nicht verschlüsselt)<br>`payload`: geheimer Save-Payload | Umschlag | – |
| `byte[] seal(byte[] header, byte[] payload, byte[] nonce)` | Versiegelt einen Payload mit vorgegebener Nonce (nur für reproduzierbare Tests; Nonces dürfen pro Schlüssel nie wiederverwendet werden). | `header`: Klartext-Metadaten<br>`payload`: geheimer Payload<br>`nonce`: 24-Byte-Nonce | Umschlag | – |
| `CrossSaveCipher.Opened open(byte[] envelope)` | Prüft und öffnet einen Umschlag. | `envelope`: Umschlag aus `seal` | Header und Payload | `AEADBadTagException`: bei jeder Manipulation oder strukturell ungültigem Umschlag |

## `CrossSaveCipher.Opened`

```text
static final record CrossSaveCipher.Opened
```

Ergebnis eines erfolgreichen Öffnens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `header` | `byte[]` | authentifizierter Klartext-Header |
| `payload` | `byte[]` | entschlüsselter Payload |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Opened(byte[] header, byte[] payload)` | – | `header`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] header()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `CrossSaveDowngradeExport`

```text
final class CrossSaveDowngradeExport
```

Writes a save in an older schema and names what gets lost (`#2397`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrossSaveDowngradeExport.Result export(Map<String, Object> state, SchemaEvolutionValidator.Snapshot newer, SchemaEvolutionValidator.Snapshot older)` | Reduces a state. | `state`: current state<br>`newer`: current schema<br>`older`: target schema | reduced state with warnings | `IllegalArgumentException`: if a field the target requires is missing or has another type |

## `CrossSaveDowngradeExport.Result`

```text
static final record CrossSaveDowngradeExport.Result
```

Result.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `Map<String, Object>` | state limited to the older schema |
| `warnings` | `List<String>` | one line per field that is dropped or no longer fits |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, Object> state, List<String> warnings)` | – | `state`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> state()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `CrossSavePlatformIdMapper`

```text
final class CrossSavePlatformIdMapper
```

Translates platform bound tokens such as prompt styles, key bindings and achievement ids when a save moves to another platform (`#2322`). Tokens without a mapping stay as they are.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrossSavePlatformIdMapper()` | Creates a mapper without entries. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CrossSavePlatformIdMapper map(String id, Map<String, String> names)` | Registers one thing under its names. | `id`: neutral id<br>`names`: name per platform | this | – |
| `Map<String, Object> translate(Map<String, ?> save, String target)` | Rewrites the string values of a save for the target platform. | `save`: loaded values; strings and lists of strings are translated<br>`target`: platform to load on | translated copy | – |

## `DefaultValueOmissionEncoder`

```text
final class DefaultValueOmissionEncoder
```

Stores only variables that differ from their declared `default` (`#2306`). Variables are addressed by their position in the declaration order; supported values are `Boolean`, `Integer`, `Long`, `Double` and `String`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(Map<String, Object> defaults, Map<String, Object> current)` | Encodes the changed variables. | `defaults`: declared defaults in declaration order<br>`current`: current values | body: count, then index and value of each changed variable | – |
| `static Map<String, Object> decode(Map<String, Object> defaults, byte[] body)` | Restores all variables. | `defaults`: declared defaults in the same order as when encoding<br>`body`: encoded changes | defaults overlaid with the changes | – |

## `DeltaChainDepthHistogram`

```text
final class DeltaChainDepthHistogram
```

Telemetry over delta chains: depth distribution, compression ratio and rebuild time (`#2345`). Recording only touches preallocated counters; when disabled it does nothing.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaChainDepthHistogram(boolean enabled)` | Creates a histogram. | `enabled`: `false` for release builds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(int depth, long rawBytes, long storedBytes, long nanos)` | Records one reconstruction. | `depth`: number of deltas applied; bucket `b` holds depths with `b` significant bits<br>`rawBytes`: size of the rebuilt state<br>`storedBytes`: bytes read for it<br>`nanos`: time needed | – | – |
| `String toJson()` | Metrics as JSON. | – | one JSON object | – |

## `DeltaCompactionJob`

```text
final class DeltaCompactionJob
```

Merges a long chain of binary deltas into one, on a virtual thread (`#2258`). Readers see an immutable `Chain` that is replaced by a single compare-and-set, so they never wait for the job. Virtual threads have no priority; the caller starts the job while the game is idle or paused.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaCompactionJob(DeltaCompactionJob.Chain initial)` | Wraps a chain. | `initial`: current chain | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeltaCompactionJob.Chain chain()` | The current chain; never blocks. | – | chain | – |
| `void append(byte[] delta)` | Adds a delta; never blocks. | `delta`: delta against `chain().latest()` | – | – |
| `Thread start()` | Compacts everything present now into base plus one delta. Deltas appended meanwhile are kept. | – | the running virtual thread | – |

## `DeltaCompactionJob.Chain`

```text
static final record DeltaCompactionJob.Chain
```

A base state followed by deltas, each against its predecessor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `base` | `byte[]` | full state |
| `deltas` | `List<byte[]>` | deltas in order |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chain(byte[] base, List<byte[]> deltas)` | Copies the list. | `base`<br>`deltas` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] latest()` | Rebuilds the newest state. | – | state after all deltas | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] base()` | – | – | – | – |
| `List<byte[]> deltas()` | – | – | – | – |

## `DeltaStreamCodec`

```text
final class DeltaStreamCodec
```

Delta-Kompression für kontinuierliche Bewegungs- und Pose-Streams (`#1160`). Jede Komponente wird aus dem rekonstruierten Wert und einer geglätteten Geschwindigkeit vorhergesagt. Nur signifikante Abweichungen werden übertragen: liegt das Residuum innerhalb von `MAX_ERROR`, wird nichts gesendet, sonst das auf `QUANTUM` gerundete Residuum als Zigzag-Varint. Unveränderte Frames werden als Lauflänge kodiert. Der Decoder rechnet mit denselben rekonstruierten Werten, daher wächst der Fehler nicht über die Zeit; der Rekonstruktionsfehler bleibt durch `MAX_ERROR` begrenzt. Format (Big-Endian Header): `int frames`, `byte components`. Danach folgt je geänderter Frame `varint(übersprungene Frames)`, `byte mask`, je markierter Komponente ein Zigzag-Varint. Abschließend steht `varint(übersprungene Frames am Ende)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `QUANTUM` | `float` | `0.125` | Quantisierungsschritt in Pixeln für übertragene Residuen. |
| `MAX_ERROR` | `float` | `0.09` | Maximaler Rekonstruktionsfehler in Pixeln (Totzone; liegt über dem halben Quantum). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(float[] samples, int components)` | Kodiert einen Strom aus Frames, deren Komponenten hintereinander im Array liegen. | `samples`: Werte in Frame-Reihenfolge, je Frame `components` Werte<br>`components`: Anzahl Komponenten je Frame (1 bis 8) | kodierte Bytes | `IllegalArgumentException`: bei ungültiger Komponentenzahl oder unpassender Arraylänge |
| `static float[] decode(byte[] data)` | Dekodiert einen mit `encode(float[], int)` erzeugten Strom. | `data`: kodierte Bytes | rekonstruierte Werte in Frame-Reihenfolge | `IllegalArgumentException`: bei ungültiger Komponentenzahl oder Lauflänge im Strom |

## `DeprecatedField`

```text
@interface DeprecatedField
```

Deklariert ein aus einem `@SaveRecord` entferntes Feld samt Fallback-Wert (`#2250`). Nur mit dieser Annotation darf der `SchemaEvolutionValidator` ein im historischen Snapshot vorhandenes Pflichtfeld als entfernt akzeptieren; ältere Leser erhalten den `fallback()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des entfernten Feldes. | – | Feldname | – |
| `String fallback()` | Fallback-Wert in Textform für Leser, die das Feld noch erwarten. | – | Fallback | – |

## `DeprecatedField.List`

```text
static @interface DeprecatedField.List
```

Container für mehrere `DeprecatedField`-Annotationen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeprecatedField[] value()` | Liefert die enthaltenen Annotationen. | – | Annotationen | – |

## `DesyncDetector`

```text
final class DesyncDetector
```

Desync-Erkennung per Zustands-Prüfsummen (`#5043`): Jeder Peer protokolliert pro Tick einen Hash seines deterministischen Zustands, tauscht aber nur alle `interval` Ticks eine `Checksum` mit den anderen Peers aus. Weicht eine empfangene Prüfsumme von der lokalen ab, wird ein `Desync` gemeldet; mit den Tick-Hashes des Fensters zwischen letztem übereinstimmendem und abweichendem Prüfpunkt (`resolve(String, long, long[])`) ergibt sich der exakte erste abweichende Tick. Hashes werden über rohe Bitmuster gebildet (`hashFloats(float[])`), es gibt keine Toleranz: schon ein einziges ULP Unterschied ist ein Desync.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesyncDetector(int interval, int historyTicks)` | Erzeugt einen Detektor. | `interval`: Abstand der Prüfpunkte in Ticks<br>`historyTicks`: Länge der lokalen Tick-Hash-Historie (muss Intervall plus Netzwerklatenz abdecken) | `IllegalArgumentException`: bei nicht positiven Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long hashFloats(float[] values)` | Hash über die rohen Bitmuster von Gleitkommawerten (keine Toleranz, `-0.0` und `NaN`-Varianten werden unterschieden). | `values`: Zustandswerte | 64-Bit-Hash | – |
| `Optional<DesyncDetector.Checksum> recordLocal(long tick, long hash)` | Protokolliert den lokalen Hash eines Ticks. | `tick`: Tick (aufsteigend, lückenlos)<br>`hash`: Zustands-Hash nach diesem Tick | Prüfsumme zum Versenden, wenn der Tick ein Prüfpunkt ist, sonst leer | – |
| `void receive(String peer, DesyncDetector.Checksum checksum)` | Verarbeitet eine von einem Peer empfangene Prüfsumme; liegt der Tick lokal noch nicht vor, wird sie vorgemerkt und beim Erreichen des Ticks verglichen. | `peer`: absendender Peer<br>`checksum`: empfangene Prüfsumme | – | – |
| `long[] localHistory(long fromTick, long toTick)` | Lokale Tick-Hashes eines Fensters (Antwort auf die Anfrage eines Peers nach einer Abweichung). | `fromTick`: erster Tick (einschließlich)<br>`toTick`: letzter Tick (einschließlich) | Hashes in Tick-Reihenfolge | `IllegalArgumentException`: wenn ein Tick des Fensters nicht mehr in der Historie liegt |
| `OptionalLong resolve(String peer, long fromTick, long[] peerHashes)` | Bestimmt aus den Tick-Hashes eines Peers den ersten abweichenden Tick. | `peer`: Peer mit gemeldetem `Desync`<br>`fromTick`: erster Tick von `peerHashes`<br>`peerHashes`: Tick-Hashes des Peers ab `fromTick` | erster Tick mit abweichendem Hash, leer wenn das Fenster keine Abweichung zeigt | – |
| `List<DesyncDetector.Desync> desyncs()` | Alle bisher gemeldeten Abweichungen (je Peer höchstens eine, in Erkennungsreihenfolge). | – | unveränderliche Liste | – |
| `OptionalLong firstDivergentTick()` | Erster per `resolve(String, long, long[])` bestätigter abweichender Tick. | – | Tick oder leer | – |
| `int interval()` | Prüfpunkt-Abstand. | – | Ticks zwischen zwei Prüfsummen | – |

## `DesyncDetector.Checksum`

```text
static final record DesyncDetector.Checksum
```

Periodisch ausgetauschte Prüfsumme.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick, auf den sich der Hash bezieht |
| `hash` | `long` | Zustands-Hash nach diesem Tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Checksum(long tick, long hash)` | – | `tick`<br>`hash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `long hash()` | – | – | – | – |

## `DesyncDetector.Desync`

```text
static final record DesyncDetector.Desync
```

Erkannte Abweichung gegenüber einem Peer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `peer` | `String` | Peer, dessen Prüfsumme abwich |
| `checkpointTick` | `long` | Prüfpunkt, an dem die Abweichung bemerkt wurde |
| `lastAgreedTick` | `long` | letzter übereinstimmender Prüfpunkt (`-1`, falls keiner existiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Desync(String peer, long checkpointTick, long lastAgreedTick)` | – | `peer`<br>`checkpointTick`<br>`lastAgreedTick` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String peer()` | – | – | – | – |
| `long checkpointTick()` | – | – | – | – |
| `long lastAgreedTick()` | – | – | – | – |

## `DesyncStacktraceCapturer`

```text
final class DesyncStacktraceCapturer
```

Keeps the latest `{@value #CAPACITY}` system events during replay verification, so a hash drift can be reported with what led to it (`#2296`). Not thread-safe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CAPACITY` | `int` | `64` | Events kept. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesyncStacktraceCapturer()` | Creates an empty buffer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void event(long tick, String kind, String detail)` | Notes an event. | `tick`: logic tick<br>`kind`: event kind<br>`detail`: name | – | – |
| `DesyncStacktraceCapturer.Report capture(long tick, String divergingKey)` | Builds the report for a divergence. | `tick`: tick<br>`divergingKey`: key | report | – |

## `DesyncStacktraceCapturer.Event`

```text
static final record DesyncStacktraceCapturer.Event
```

One event.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | logic tick |
| `kind` | `String` | for example `label`, `java` or `asset` |
| `detail` | `String` | name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long tick, String kind, String detail)` | – | `tick`<br>`kind`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `DesyncStacktraceCapturer.Report`

```text
static final record DesyncStacktraceCapturer.Report
```

A report.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | tick of the divergence |
| `divergingKey` | `String` | first differing state key |
| `events` | `List<DesyncStacktraceCapturer.Event>` | preceding events, oldest first |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(long tick, String divergingKey, List<DesyncStacktraceCapturer.Event> events)` | – | `tick`<br>`divergingKey`<br>`events` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `String divergingKey()` | – | – | – | – |
| `List<DesyncStacktraceCapturer.Event> events()` | – | – | – | – |

## `DeterministicCallbackPriorityQueue`

```text
final class DeterministicCallbackPriorityQueue
```

Runs callbacks of a logic tick in registration order, whatever order the threads deliver them (`#2359`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeterministicCallbackPriorityQueue()` | Creates an empty queue. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long register()` | Reserves a position; call from the logic thread. | – | sequence number for `deliver` | – |
| `void deliver(long tick, long number, Runnable callback)` | Hands over a callback from any thread. | `tick`: tick to run in<br>`number`: registration number<br>`callback`: callback | – | – |
| `void run(long tick)` | Runs everything delivered for a tick. | `tick`: tick | – | – |

## `DeterministicGuidGenerator`

```text
final class DeterministicGuidGenerator
```

Reproducible version 5 UUIDs from run seed, scope and counter (`#2330`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeterministicGuidGenerator(long runSeed, String scope)` | Creates a generator. | `runSeed`: seed of the run<br>`scope`: for example the minigame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UUID next()` | Next id. | – | UUID version 5 | – |

## `DeterministicTimerScheduler`

```text
final class DeterministicTimerScheduler
```

Timers counted in logic ticks instead of wall-clock time (`#2301`). Due timers run in the order of their due tick and then of their creation, however many ticks pass per frame. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeterministicTimerScheduler()` | Creates a scheduler at tick zero. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void after(long ticks, Runnable action)` | Schedules an action. | `ticks`: delay, at least `1`<br>`action`: action | – | – |
| `void tick()` | Advances one logic tick and runs the due timers. | – | – | – |
| `long now()` | Current logic tick. | – | tick | – |

## `DeterministicWorld`

```text
final class DeterministicWorld
```

Deterministische Simulations-Schicht (`#5023`): Spiellogik läuft in einem festen Tick über registrierte `TickSystem`e in Registrierungsreihenfolge, Entitäten werden stets in aufsteigender Slot-Reihenfolge besucht, alle Komponenten sind Q16.16-Festkommawerte (`de.swfdtf.math.FixedPoint`) und der Zufall stammt aus einem geseedeten SplitMix64-Strom. Damit ergeben identische Eingaben auf jeder JVM identische Zustände. Jede Entität besitzt die Komponenten Position (`x`, `y`), Geschwindigkeit (`vx`, `vy`) und ein freies Datenfeld (`data`). Neue Entitäten belegen immer den kleinsten freien Slot. Der Zustand lässt sich in ein festes Binär-Layout schreiben (`writeTo(ByteBuffer)`) – jede Entität hat einen festen Offset, sodass unveränderte Entitäten in Rollback-Snapshots (`RollbackStateRing`) byte-identisch bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1262769969` | Magic des Binär-Layouts (`"KDW1"`). |
| `HEADER_BYTES` | `int` | `24` | Größe des Kopfes im Binär-Layout in Bytes. |
| `SLOT_BYTES` | `int` | `24` | Bytes je Entitäts-Slot im Binär-Layout. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeterministicWorld(long seed, int capacity)` | Erzeugt eine leere Welt. | `seed`: Startwert des Zufallsstroms<br>`capacity`: maximale Anzahl Entitäten | `IllegalArgumentException`: bei nicht positiver Kapazität |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DeterministicWorld addSystem(DeterministicWorld.TickSystem system)` | Registriert ein System; die Ausführungsreihenfolge entspricht der Registrierungsreihenfolge. | `system`: System | diese Welt | – |
| `int spawn(int x, int y, int vx, int vy, int value)` | Erzeugt eine Entität im kleinsten freien Slot. | `x`: Position x (Q16.16)<br>`y`: Position y (Q16.16)<br>`vx`: Geschwindigkeit x (Q16.16 je Tick)<br>`vy`: Geschwindigkeit y (Q16.16 je Tick)<br>`value`: freies Datenfeld | Entitäts-ID (= Slot) oder `-1`, wenn die Welt voll ist | – |
| `boolean despawn(int id)` | Entfernt eine Entität. | `id`: Entitäts-ID | `true`, wenn sie lebte | – |
| `void step(long input)` | Führt einen Tick aus: alle Systeme in Registrierungsreihenfolge, danach wird der Tick hochgezählt. | `input`: Eingabewort dieses Ticks (vom Input-Tape) | – | – |
| `void run(long[] tape)` | Spielt ein komplettes Input-Tape ab. | `tape`: Eingabewort je Tick | – | – |
| `int nextAlive(int fromId)` | Liefert die nächste lebende Entität ab einer ID (stabile Iteration in aufsteigender Reihenfolge). | `fromId`: erste zu prüfende ID | ID oder `-1` | – |
| `boolean isAlive(int id)` | Prüft, ob eine Entität lebt. | `id`: Entitäts-ID | `true`, wenn lebendig | – |
| `long nextRandom()` | Nächster 64-Bit-Zufallswert (SplitMix64). | – | Zufallswert | – |
| `int nextInt(int bound)` | Gleichverteilte Ganzzahl in `[0, bound)` (Multiplikationsverfahren, plattformunabhängig). | `bound`: obere Grenze (exklusiv, positiv) | Zufallszahl | `IllegalArgumentException`: bei nicht positiver Grenze |
| `int x(int id)` | Position x. | `id`: Entitäts-ID | Q16.16-Wert | – |
| `int y(int id)` | Position y. | `id`: Entitäts-ID | Q16.16-Wert | – |
| `int vx(int id)` | Geschwindigkeit x. | `id`: Entitäts-ID | Q16.16-Wert je Tick | – |
| `int vy(int id)` | Geschwindigkeit y. | `id`: Entitäts-ID | Q16.16-Wert je Tick | – |
| `int data(int id)` | Freies Datenfeld. | `id`: Entitäts-ID | Wert | – |
| `void setPosition(int id, int x, int y)` | Setzt die Position. | `id`: Entitäts-ID<br>`x`: Q16.16<br>`y`: Q16.16 | – | – |
| `void setVelocity(int id, int vx, int vy)` | Setzt die Geschwindigkeit. | `id`: Entitäts-ID<br>`vx`: Q16.16 je Tick<br>`vy`: Q16.16 je Tick | – | – |
| `void setData(int id, int value)` | Setzt das freie Datenfeld. | `id`: Entitäts-ID<br>`value`: Wert | – | – |
| `long tick()` | Aktueller Tick (Anzahl ausgeführter Ticks). | – | Tick | – |
| `int entityCount()` | Anzahl lebender Entitäten. | – | Anzahl | – |
| `int capacity()` | Maximale Anzahl Entitäten. | – | Kapazität | – |
| `long stateHash()` | Deterministischer 64-Bit-Zustands-Hash über Tick, Zufallszustand und alle lebenden Entitäten in Slot-Reihenfolge. | – | Hash | – |
| `int serializedSize()` | Größe des Binär-Layouts in Bytes. | – | `HEADER_BYTES + capacity * SLOT_BYTES` | – |
| `void writeTo(ByteBuffer out)` | Schreibt den Zustand ab der aktuellen Position (festes Layout, Big-Endian); Systeme werden nicht serialisiert. | `out`: Zielpuffer mit mindestens `serializedSize()` freien Bytes | – | – |
| `void readFrom(ByteBuffer in)` | Liest einen mit `writeTo(ByteBuffer)` geschriebenen Zustand ab der aktuellen Position. | `in`: Quellpuffer | – | `IllegalArgumentException`: bei falscher Magic oder abweichender Kapazität |

## `DeterministicWorld.TickSystem`

```text
static interface DeterministicWorld.TickSystem
```

Ein System der Spiellogik; wird einmal pro Tick in Registrierungsreihenfolge aufgerufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tick(DeterministicWorld world, long tick, long input)` | Führt das System für einen Tick aus. | `world`: Welt<br>`tick`: aktueller Tick (vor dem Hochzählen)<br>`input`: Eingabewort dieses Ticks | – | – |

## `DeviceSessionRegistry`

```text
final class DeviceSessionRegistry
```

Client devices taking part in cloud sync (`#2280`). Devices are told apart by a random UUID kept on the device, never by host name. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceSessionRegistry()` | Creates an empty registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String localDeviceId(Path file)` | Reads this device's id, creating it on first use. | `file`: local file outside the synced folder | UUID string | `IOException`: on file errors |
| `void record(DeviceSessionRegistry.Device device)` | Records a device; of two entries with one id the newer one stays. | `device`: entry | – | – |
| `Map<String, DeviceSessionRegistry.Device> devices()` | Known devices. | – | copy keyed by device id | – |

## `DeviceSessionRegistry.Device`

```text
static final record DeviceSessionRegistry.Device
```

One device.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deviceId` | `String` | persistent UUID |
| `hostName` | `String` | name for diagnostics |
| `os` | `String` | operating system |
| `engineVersion` | `String` | engine version |
| `lastSync` | `Instant` | last synchronization |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Device(String deviceId, String hostName, String os, String engineVersion, Instant lastSync)` | – | `deviceId`<br>`hostName`<br>`os`<br>`engineVersion`<br>`lastSync` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String deviceId()` | – | – | – | – |
| `String hostName()` | – | – | – | – |
| `String os()` | – | – | – | – |
| `String engineVersion()` | – | – | – | – |
| `Instant lastSync()` | – | – | – | – |

## `DotGraphTimelineExporter`

```text
final class DotGraphTimelineExporter
```

Renders a save tree as Mermaid flowchart or Graphviz graph with node statistics (`#2271`). Command line: `<input.tsv> <output.mmd|output.dot>`; each input line is `id<TAB>parentId<TAB>label`, with an empty parent for a root.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mermaid(List<DotGraphTimelineExporter.Node> nodes)` | Builds a Mermaid flowchart. | `nodes`: tree | `.mmd` content | – |
| `static String dot(List<DotGraphTimelineExporter.Node> nodes)` | Builds a Graphviz graph. | `nodes`: tree | `.dot` content | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Command line entry without `System.exit`. | `args`: input and output path<br>`out`: normal output<br>`err`: error output | exit code: 0 done, 1 file error, 2 wrong usage | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `DotGraphTimelineExporter.Node`

```text
static final record DotGraphTimelineExporter.Node
```

One node of the tree.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique id |
| `parent` | `String` | parent id, empty for a root |
| `label` | `String` | text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, String parent, String label)` | – | `id`<br>`parent`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String parent()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `Ed25519`

```text
final class Ed25519
```

Dünne Hülle um das JDK-Ed25519 (RFC 8032, `SunEC`) für Save-Manifeste (`#2241`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIGNATURE_LENGTH` | `int` | `64` | Länge einer Signatur in Bytes. |
| `PUBLIC_KEY_LENGTH` | `int` | `32` | Länge eines rohen öffentlichen Schlüssels in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyPair generateKeyPair()` | Erzeugt ein neues Schlüsselpaar. | – | Schlüsselpaar | – |
| `static byte[] sign(PrivateKey privateKey, byte[] message)` | Signiert eine Nachricht. | `privateKey`: privater Schlüssel<br>`message`: Nachricht | 64-Byte-Signatur | `InvalidKeyException`: bei ungeeignetem Schlüssel |
| `static boolean verify(PublicKey publicKey, byte[] message, byte[] signature)` | Prüft eine Signatur. | `publicKey`: öffentlicher Schlüssel<br>`message`: Nachricht<br>`signature`: Signatur | `true` nur bei gültiger Signatur | – |
| `static byte[] rawPublicKey(PublicKey publicKey)` | Rohe 32-Byte-Kodierung eines öffentlichen Schlüssels (zum Einbetten in den Client). | `publicKey`: öffentlicher Ed25519-Schlüssel | 32 Bytes | – |
| `static PublicKey publicKeyFromRaw(byte[] raw)` | Rekonstruiert einen öffentlichen Schlüssel aus seiner rohen 32-Byte-Kodierung. | `raw`: 32 Bytes | öffentlicher Schlüssel | `IllegalArgumentException`: bei falscher Länge oder ungültigem Punkt |

## `Ed25519SaveManifestSigner`

```text
final class Ed25519SaveManifestSigner
```

Asymmetrische Manipulationsprüfung für Export-Save-Manifeste sowie Speedrun-/Achievement-Checkpoints (`#2241`). Das Manifest ist eine Schlüssel/Wert-Tabelle (z. B. `achievement.true_ending=true`, `speedrun.split.3=183422`), die kanonisch (Schlüssel sortiert, UTF-8, längenpräfixiert) serialisiert und mit Ed25519 signiert wird. Nur der Build-/Server-Signierer hält den privaten Schlüssel; der Client prüft mit dem öffentlichen Schlüssel und kann daraus keine gültige Signatur für geänderte Inhalte erzeugen. Format: `"KSIG" | Version 1 | int Manifestlänge | Manifest | 64-Byte-Signatur`; Manifest: `"KSMF" | int Anzahl | (int Länge, UTF-8-Schlüssel, int Länge, UTF-8-Wert)*`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ed25519SaveManifestSigner(PrivateKey signingKey)` | Erzeugt einen Signierer. | `signingKey`: privater Ed25519-Schlüssel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] sign(Map<String, String> entries)` | Signiert ein Manifest. | `entries`: Einträge | signiertes Manifest | `InvalidKeyException`: bei ungeeignetem Schlüssel |
| `static SortedMap<String, String> verify(PublicKey publicKey, byte[] signedManifest)` | Prüft ein signiertes Manifest mit dem öffentlichen Schlüssel und liefert dessen Einträge. | `publicKey`: öffentlicher Ed25519-Schlüssel<br>`signedManifest`: signiertes Manifest | unveränderliche, sortierte Einträge | `SignatureException`: bei ungültiger Signatur oder beschädigtem Format |
| `static byte[] canonicalBytes(Map<String, String> entries)` | Kanonische Bytes eines Manifests (Schlüssel sortiert). | `entries`: Einträge | kanonische Kodierung | – |
| `static SortedMap<String, String> parseCanonical(byte[] manifest)` | Liest eine kanonische Manifest-Kodierung. | `manifest`: kanonische Bytes | unveränderliche, sortierte Einträge | `SignatureException`: bei beschädigtem Format |

## `EncryptedTempSpillBuffer`

```text
final class EncryptedTempSpillBuffer extends OutputStream
```

Buffer for large save transactions that moves to an encrypted temp file above a limit (`#2360`). The key exists only in memory and the file is opened with `DELETE_ON_CLOSE`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_THRESHOLD` | `int` | `16777216` | Default limit before spilling. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EncryptedTempSpillBuffer(Path directory, int threshold)` | Creates a buffer. | `directory`: where to spill<br>`threshold`: bytes kept in memory | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(int b)` | – | `b` | – | `IOException` |
| `void write(byte[] buffer, int offset, int length)` | – | `buffer`<br>`offset`<br>`length` | – | `IOException` |
| `boolean spilled()` | Whether data went to disk. | – | `true` after spilling | – |
| `void writeTo(OutputStream out)` | Writes the whole content to a stream. | `out`: receiver | – | `IOException`: on read errors or a manipulated file |
| `void close()` | – | – | – | `IOException` |

## `EndingsManager`

```text
class EndingsManager
```

Manages branching story ending definitions (including parent-child tree links for flowchart / endings-tree UIs) and tracks persistent completion statistics via `PersistentAccess`. Thread-safe across script execution and extras UI rendering threads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndingsManager(PersistentAccess persistentAccess)` | Creates an `EndingsManager` backed by the specified persistent store. | `persistentAccess`: cross-save persistent storage implementation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(EndingsManager.EndingDef ending)` | Registers or updates a story ending definition in declaration order. | `ending`: ending definition to register | – | – |
| `boolean unlock(String id)` | Marks a story ending as reached in `PersistentAccess`. | `id`: ending identifier | `true` if newly unlocked, `false` if already unlocked or invalid | – |
| `boolean isUnlocked(String id)` | Returns whether the given story ending has been reached. | `id`: ending identifier | `true` if unlocked | – |
| `List<EndingsManager.EndingDef> getAllEndings()` | Returns an immutable list of all registered ending definitions in registration order. | – | all registered endings | – |
| `Optional<EndingsManager.EndingDef> getEnding(String id)` | Looks up a registered ending definition by identifier. | `id`: ending identifier | matching `EndingDef`, or `Optional#empty()` if not registered | – |
| `List<EndingsManager.EndingDef> getChildEndings(String parentEndingId)` | Returns all registered endings whose `parentEndingId` equals the specified identifier. Passing `null` returns root endings in the tree. | `parentEndingId`: parent ending identifier or `null` for root nodes | immutable list of child endings in registration order | – |
| `double getCompletionPercentage()` | Computes the overall ending completion percentage in the range `[0.0, 100.0]`. | – | completion percentage, or `0.0` if no endings are registered | – |
| `int getUnlockedCount()` | Counts how many registered endings have been unlocked. | – | unlocked registered ending count | – |
| `int getTotalCount()` | Returns the total number of registered endings. | – | total registered ending count | – |

## `EndingsManager.EndingDef`

```text
static final record EndingsManager.EndingDef
```

Immutable definition of a story ending node in the narrative branch tree.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique ending identifier (non-null, non-blank) |
| `title` | `String` | human-readable ending title |
| `description` | `String` | summary or hint text for the ending |
| `branchLabel` | `String` | route or decision branch label leading to this ending |
| `parentEndingId` | `String` | optional parent ending/node identifier in the route tree (nullable for roots) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndingDef(String id, String title, String description, String branchLabel, String parentEndingId)` | Validates and normalizes ending metadata fields. | `id`<br>`title`<br>`description`<br>`branchLabel`<br>`parentEndingId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String branchLabel()` | – | – | – | – |
| `String parentEndingId()` | – | – | – | – |

## `EphemeralBrowserWasmSaveBridge`

```text
final class EphemeralBrowserWasmSaveBridge
```

Streaming-fähige `KStateV2`-Speicherbrücke für Wasm-/Browser-Builds (`#2421`). Ein Spielstand wird in Segmente zerlegt, die je ein eigener, prüfsummengesicherter `KStateV2Codec`-Container sind. Große `byte[]`-Werte verteilen sich auf mehrere Segmente; alle anderen Werte bleiben ungeteilt. Nach jedem Segment läuft `pause`, damit ein Browser-Build den Hauptthread freigibt. Das Manifest wird zuletzt geschrieben: Bis dahin bleibt der vorige Stand lesbar. Die Ablage (OPFS, IndexedDB, Speicher im Test) liefert ein `ChunkStore`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EphemeralBrowserWasmSaveBridge(EphemeralBrowserWasmSaveBridge.ChunkStore store, int chunkBytes, Runnable pause)` | Erzeugt die Brücke. | `store`: Ablage<br>`chunkBytes`: Zielgröße eines Segments in Byte (`>= 1024`)<br>`pause`: läuft nach jedem Segment (gibt im Browser den Hauptthread frei) | `IllegalArgumentException`: bei zu kleiner Segmentgröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int save(String slot, Map<String, ?> state)` | Schreibt einen Spielstand segmentweise. | `slot`: Slot-Name ohne `/`<br>`state`: Werte in den von `KStateV2Codec` unterstützten Typen | Anzahl geschriebener Segmente | `IOException`: bei Ablagefehlern (der vorige Stand bleibt erhalten) |
| `Map<String, Object> load(String slot)` | Lädt einen Spielstand segmentweise. | `slot`: Slot-Name | Werte oder `null`, wenn der Slot leer ist | `IOException`: bei Ablagefehlern oder fehlenden Segmenten<br>`CorruptSaveHeaderException`: bei beschädigten Segmenten |

## `EphemeralBrowserWasmSaveBridge.ChunkStore`

```text
static interface EphemeralBrowserWasmSaveBridge.ChunkStore
```

Schlüssel-Byte-Ablage; Aufrufe dürfen den aufrufenden (nicht den Haupt-)Thread blockieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(String key, byte[] data)` | Schreibt oder ersetzt einen Block. | `key`: Schlüssel<br>`data`: Inhalt | – | `IOException`: bei Schreibfehlern |
| `byte[] get(String key)` | Liest einen Block. | `key`: Schlüssel | Inhalt oder `null`, wenn der Schlüssel fehlt | `IOException`: bei Lesefehlern |
| `void delete(String key)` | Löscht einen Block, falls vorhanden. | `key`: Schlüssel | – | `IOException`: bei Fehlern |

## `EpochReclaimer`

```text
final class EpochReclaimer
```

Epoch-Based Reclamation für verwaiste Copy-on-Write-Blöcke (`#2230`). Leser betreten mit `pin()` einen kritischen Abschnitt und veröffentlichen dabei die aktuelle globale Epoche. Schreiber hängen eine alte Version zuerst aus (z. B. per CAS) und übergeben deren Freigabe-Aktion an `retire(Runnable)`. Die globale Epoche rückt nur vor, wenn alle aktiven Leser die aktuelle Epoche beobachtet haben; ein in Epoche `e` zurückgezogener Block wird erst ab globaler Epoche `e + 2` freigegeben – dann kann kein Leser mehr eine Referenz darauf halten. Freigaben laufen inkrementell im Thread des Aufrufers (`tryLock`, kein Stop-the-World, Leser werden nie blockiert). Geeignet für `CowArena.Buffer`-Versionen (`Buffer::release`) und HAMT-Wurzeln (`PersistentStateTrie`). Die Klasse ist threadsicher; Guards sind pro Thread verschachtelbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EpochReclaimer()` | Erzeugt einen Reclaimer in Epoche 0. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EpochReclaimer.Guard pin()` | Betritt einen kritischen Abschnitt; innerhalb dürfen veröffentlichte Versionen gelesen werden. | – | Guard | – |
| `void retire(Runnable reclaim)` | Übergibt die Freigabe eines bereits ausgehängten Blocks; sie läuft, sobald kein Leser ihn mehr sehen kann. | `reclaim`: Freigabe-Aktion (genau einmal ausgeführt) | – | – |
| `boolean tryAdvance()` | Versucht, die globale Epoche vorzurücken. | – | `true`, wenn vorgerückt wurde | – |
| `int reclaim()` | Rückt die Epoche wenn möglich vor und gibt alle sicher freigebbaren Blöcke frei (nicht blockierend). | – | Anzahl in diesem Aufruf freigegebener Blöcke | – |
| `int drain()` | Gibt in einer Ruhephase (keine aktiven Leser) alle ausstehenden Blöcke frei. | – | Anzahl freigegebener Blöcke | – |
| `long epoch()` | Liefert die aktuelle globale Epoche. | – | Epoche | – |
| `long retiredCount()` | Liefert die Anzahl bisher zurückgezogener Blöcke. | – | zurückgezogene Blöcke | – |
| `long reclaimedCount()` | Liefert die Anzahl bisher freigegebener Blöcke. | – | freigegebene Blöcke | – |
| `int pendingCount()` | Liefert die Anzahl zurückgezogener, noch nicht freigegebener Blöcke. | – | ausstehende Blöcke | – |

## `EpochReclaimer.Guard`

```text
final class EpochReclaimer.Guard implements AutoCloseable
```

Kritischer Leseabschnitt; per try-with-resources schließen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Verlässt den kritischen Abschnitt. | – | – | – |

## `FactionReputationSystem`

```text
final class FactionReputationSystem
```

Fraktionsruf- und Gesinnungs-System (`#4048`): Ruf je Fraktion im Bereich `{@value #MIN}`..`{@value #MAX}`, diskrete `Tier`s, frei setzbare Schwellenwerte und eine Interferenz-Matrix. Eine Rufänderung bei Fraktion `A` wirkt mit dem Faktor `matrix[A][B]` (gerundet) direkt — nicht kaskadierend — auf jede Fraktion `B`; ein negativer Faktor modelliert Erzrivalen. Jeder Stufenwechsel meldet `ReputationTierChanged`, jedes Überschreiten eines Schwellenwerts `ReputationThresholdCrossed`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN` | `int` | `-1000` | Untergrenze des Rufs. |
| `MAX` | `int` | `1000` | Obergrenze des Rufs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FactionReputationSystem()` | Erzeugt ein leeres Rufsystem ohne Fraktionen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerFaction(String faction, int initial)` | Registriert eine Fraktion. | `faction`: Fraktion<br>`initial`: Startwert (wird auf den Bereich begrenzt) | – | – |
| `void setInterference(String source, String target, double factor)` | Setzt einen Eintrag der Interferenz-Matrix. | `source`: Fraktion, deren Ruf sich ändert<br>`target`: beeinflusste Fraktion (`!= source`)<br>`factor`: Faktor (z. B. `-0.5` für Erzrivalen) | – | – |
| `void addThreshold(String faction, int threshold)` | Fügt einen Schwellenwert hinzu. | `faction`: Fraktion<br>`threshold`: Schwellenwert | – | – |
| `void addListener(Consumer<FactionReputationSystem.ReputationEvent> listener)` | Registriert einen Listener. | `listener`: Listener | – | – |
| `int reputation(String faction)` | Liefert den Ruf. | `faction`: Fraktion | Rufwert | – |
| `FactionReputationSystem.Tier tier(String faction)` | Liefert die Stufe. | `faction`: Fraktion | Stufe | – |
| `void change(String faction, int delta)` | Ändert den Ruf einer Fraktion und wendet die Interferenz-Matrix auf alle beeinflussten Fraktionen an. | `faction`: Fraktion<br>`delta`: Änderung | – | – |

## `FactionReputationSystem.ReputationChanged`

```text
static final record FactionReputationSystem.ReputationChanged implements FactionReputationSystem.ReputationEvent
```

Rufwert geändert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `faction` | `String` | Fraktion |
| `from` | `int` | alter Wert |
| `to` | `int` | neuer Wert |
| `source` | `String` | auslösende Fraktion (`faction` selbst oder Interferenz-Quelle) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReputationChanged(String faction, int from, int to, String source)` | – | `faction`<br>`from`<br>`to`<br>`source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String faction()` | – | – | – | – |
| `int from()` | – | – | – | – |
| `int to()` | – | – | – | – |
| `String source()` | – | – | – | – |

## `FactionReputationSystem.ReputationEvent`

```text
static sealed interface FactionReputationSystem.ReputationEvent
```

Ereignis des Rufsystems.
