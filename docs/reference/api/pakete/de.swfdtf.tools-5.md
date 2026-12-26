# `de.swfdtf.tools`: PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils bis RenderParityReport

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils`

```text
static final class PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils
```

Content-addressable asset deduplication helper (`#0789`) and deterministic/streaming VPAK utilities (`#0774`, `#0775`, `#0779`, `#0780`, `#0800`, `#0801`, `#0815`, `#0828`, `#0829`, `#0842`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArchiveSecurityAndPerfUtils()` | Creates an `ArchiveSecurityAndPerfUtils`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isPreCompressedMedia(String relativePath)` | Returns whether an asset format is already compressed so archivers use Store mode (`#0774`). | `relativePath`: archive path | `true` for PNG/OGG/JPEG/WEBP media | – |
| `static byte[] readFileRangeStreaming(Path file, long offset, int length)` | Reads a specific byte range from disk via `FileChannel` without buffering the whole file (`#0775`, `#0829`). | `file`: source file path<br>`offset`: byte start offset (`>= 0`)<br>`length`: byte count to read (`>= 0`) | exact read bytes | `IOException`: if read fails |
| `static PackagingAndDistributionServices.PackagingReport analyzeAndCompressParallel(Map<String, byte[]> filesByPath, Set<String> excludedPaths, int threadCount)` | Compresses entries in parallel over `threadCount` workers keeping deterministic sorted TOC order and zeroed timestamps, returning bit-identical output SHA-256 across runs (`#0779`, `#0800`, `#0807`, `#0811`, `#0816`). | `filesByPath`: sorted/arbitrary map of relative path -&gt; raw bytes<br>`excludedPaths`: optional unused paths omitted from release pack (`#0811`)<br>`threadCount`: worker threads (`>= 1`) | `PackagingReport` summary | `IOException`: if parallel compression fails |
| `static Map<String, String> buildContentDeduplicationIndex(Map<String, byte[]> logicalFiles)` | Deduplicates identical asset byte payloads via SHA-256 content-addressable storage while preserving all logical archive path bindings (`#0789`). | `logicalFiles`: map of logical path -&gt; raw bytes | map of logical path -&gt; shared SHA-256 content hash | – |
| `static Map<String, byte[]> applyDeltaPatch(Map<String, byte[]> currentEntries, String actualBaseSha, PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle patch)` | Applies a `DeltaPatchBundle` strictly verifying base SHA-256 before mutating entries (`#0780`). | `currentEntries`: existing base archive map<br>`actualBaseSha`: computed SHA-256 hex digest of base archive<br>`patch`: patch delta bundle | patched sorted entry map | – |
| `static KeyPair generateEd25519KeyPair()` | Generates a Java 21 native `Ed25519` signing keypair (`#0815`). | – | `KeyPair` using Ed25519 | – |
| `static byte[] signEd25519(byte[] data, PrivateKey privateKey)` | Signs arbitrary archive bytes with Ed25519 (`#0815`). | `data`: archive bytes<br>`privateKey`: signing key | Ed25519 signature bytes | – |
| `static void verifyEd25519OrThrow(byte[] data, byte[] signature, PublicKey publicKey)` | Verifies archive Ed25519 signature, throwing `SecurityException` on tampering (`#0815`). | `data`: archive bytes<br>`signature`: signature bytes<br>`publicKey`: verification public key | – | – |
| `static List<Path> extractZipSafely(Path zipPath, Path targetDir, long maxUncompressedBytes, PackagingAndDistributionServices.ExtractionProgressListener listener)` | Extracts ZIP project/mod template enforcing Zip-Slip protection (`#0801`), ZIP bomb byte limit (`#0842`), and optional progress callback (`#0828`). | `zipPath`: input ZIP archive<br>`targetDir`: destination directory<br>`maxUncompressedBytes`: bomb limit across all entries before allocation<br>`listener`: optional extraction progress callback | list of extracted target files | `IOException`: if archive exceeds limits, escapes destination, or I/O fails |
| `static String sha256Hex(byte[] bytes)` | Computes lowercase SHA-256 hex digest. | `bytes`: payload bytes | 64-char SHA-256 hex string | – |

## `PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle`

```text
static final record PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle
```

Delta manifest pairing base archive SHA-256 against changed/deleted entry lists (`#0780`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseArchiveSha256` | `String` | required SHA-256 hex digest of v1.0.0 base archive |
| `updatedPayloads` | `Map<String, byte[]>` | changed or added entries map |
| `deletedPaths` | `List<String>` | removed entry paths |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaPatchBundle(String baseArchiveSha256, Map<String, byte[]> updatedPayloads, List<String> deletedPaths)` | – | `baseArchiveSha256`<br>`updatedPayloads`<br>`deletedPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseArchiveSha256()` | – | – | – | – |
| `Map<String, byte[]> updatedPayloads()` | – | – | – | – |
| `List<String> deletedPaths()` | – | – | – | – |

## `PackagingAndDistributionServices.ExtractionProgressListener`

```text
static interface PackagingAndDistributionServices.ExtractionProgressListener
```

Extraction progress listener callback (`#0828`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onEntryProgress(int currentEntry, int totalEntries, String fileName)` | Invoked before extracting each archive entry. | `currentEntry`: 1-based current index<br>`totalEntries`: total entry count<br>`fileName`: normalized entry path | – | – |

## `PackagingAndDistributionServices.LauncherAndComplianceGenerator`

```text
static final class PackagingAndDistributionServices.LauncherAndComplianceGenerator
```

Generates OS-tuned launcher scripts, third-party legal attributions, troubleshooting HTML, store/build manifests, GitHub Actions CI YAML, and crash reports (`#0777`, `#0782`, `#0786`, `#0788`, `#0803`–`#0805`, `#0809`, `#0818`, `#0821`, `#0826`, `#0837`, `#0841`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LauncherAndComplianceGenerator()` | Creates a `LauncherAndComplianceGenerator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String buildUnixLauncherScript(int maxHeapMb, boolean enablePerfOverlay)` | Generates POSIX shell launcher script with Java &gt;= 21 guard, G1GC tuning, optional macOS `-XstartOnFirstThread`, optional `--perf-overlay`, and `"$@"` arg passthrough (`#0777`, `#0803`, `#0809`, `#0821`, `#0841`). | `maxHeapMb`: configured `-Xmx` size in MiB<br>`enablePerfOverlay`: default perf overlay toggle | bash script string | – |
| `static String buildWindowsBatchLauncher(int maxHeapMb)` | Generates Windows batch launcher with `%*` passthrough and G1GC flags (`#0777`, `#0821`). | `maxHeapMb`: configured max heap in MiB | batch script content | – |
| `static String buildThirdPartyNoticeText(String projectTitle)` | Generates third-party open-source `NOTICE.txt` synchronizing versions from `build.gradle` (`#0782`, `#0837`). | `projectTitle`: project display name | formatted attribution notice | – |
| `static String buildOfflineTroubleshootingHtml(String gameTitle)` | Builds offline diagnostic `TROUBLESHOOTING.html` containing zero network/telemetry links (`#0805`). | `gameTitle`: title of exported game | self-contained HTML help page | – |
| `static String buildStoreManifestJson(Path projectDir, String title, String defaultLang)` | Generates `store_manifest.json` deriving supported languages from `tl/` and default language (`#0826`). | `projectDir`: root directory<br>`title`: project title<br>`defaultLang`: base language | formatted JSON manifest | `IOException`: if directory read fails |
| `static Path writeCrashReport(Path targetDir, String engineVersion, String gitCommit, Throwable failure)` | Writes standalone crash report file containing EngineVersion, OS, Java version, and stacktrace (`#0786`, `#0818`). | `targetDir`: output folder<br>`engineVersion`: KAGAYAKI version<br>`gitCommit`: commit hash (nullable)<br>`failure`: captured exception | written report file path | `IOException`: if writing fails |
| `static String buildStarterGithubActionsWorkflow()` | Generates starter GitHub Actions CI workflow YAML for automated linting &amp; Gradle checks (`#0788`). | – | YAML workflow content | – |

## `PackagingAndDistributionServices.PackagingReport`

```text
static final record PackagingAndDistributionServices.PackagingReport
```

Packaging throughput and media size summary (`#0807`, `#0816`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rawBytes` | `long` | total uncompressed bytes |
| `compressedBytes` | `long` | total packed payload bytes |
| `elapsedMs` | `long` | wall-clock duration in milliseconds |
| `topLargestPaths` | `List<String>` | top-10 largest relative entry paths |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackagingReport(long rawBytes, long compressedBytes, long elapsedMs, List<String> topLargestPaths)` | – | `rawBytes`<br>`compressedBytes`<br>`elapsedMs`<br>`topLargestPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double compressionRatio()` | Computes compression ratio in `[0, 1]` (lower = smaller output). | – | compressed / raw ratio | – |
| `double throughputMbPerSec()` | Computes throughput in MiB/s. | – | packaging throughput | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long rawBytes()` | – | – | – | – |
| `long compressedBytes()` | – | – | – | – |
| `long elapsedMs()` | – | – | – | – |
| `List<String> topLargestPaths()` | – | – | – | – |

## `PackagingAndDistributionServices.PlatformTarget`

```text
static final enum PackagingAndDistributionServices.PlatformTarget
```

Target OS distribution filter trimming unused native libraries (`#0776`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS_ONLY` | macOS Intel + ARM64 only. |
| `WINDOWS_ONLY` | Windows x64 + ARM64 only. |
| `LINUX_ONLY` | Linux x64 + ARM64 only. |
| `ALL_DESKTOP` | All desktop OSes combined. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PackagingAndDistributionServices.PlatformTarget[] values()` | – | – | – | – |
| `static PackagingAndDistributionServices.PlatformTarget valueOf(String name)` | – | `name` | – | – |
| `boolean includesClassifier(String classifier)` | Returns whether a dependency native classifier should be bundled for this target (`#0776`). | `classifier`: e.g. `"natives-windows"` | `true` if needed | – |

## `PackagingAndDistributionServices.PortabilityAndReleaseValidator`

```text
static final class PackagingAndDistributionServices.PortabilityAndReleaseValidator
```

Cross-platform filename/portability checks, lockfile concurrency protection, isolated Studio temp build dirs, Git release-notes formatter, update manifest parser, demo edition filter, and `build.gradle` version &amp; LWJGL native sync verification (`#0790`, `#0792`, `#0795`, `#0802`, `#0819`, `#0820`, `#0825`, `#0832`, `#0834`–`#0836`, `#0843`, `#0844`, `#0846`, `#0849`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortabilityAndReleaseValidator()` | Creates a `PortabilityAndReleaseValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<FileChannel> tryAcquireSaveDirLock(Path lockFile)` | Acquires exclusive project lockfile protecting `saves/` against dual-instance writes (`#0790`). | `lockFile`: target lockfile path | opened channel holding exclusive `FileLock` if free, empty if already locked | `IOException`: if opening lockfile fails |
| `static Path allocateIsolatedBuildDir(Path baseTempDir, String projectName)` | Returns unique isolated temporary compile/workspace path preventing multi-instance collision (`#0846`). | `baseTempDir`: base temp dir<br>`projectName`: project key | normalized isolated path containing PID &amp; UUID suffix | – |
| `static List<String> auditCrossPlatformFilenames(List<String> referencedPaths, Set<String> actualDiskPaths)` | Detects case-sensitive path mismatches between referenced paths and physical disk files (`#0835`) plus Windows reserved filenames (`#0836`). | `referencedPaths`: logical paths referenced by scripts<br>`actualDiskPaths`: actual relative file paths on filesystem | list of portability error strings | – |
| `static void assertSafeExportOutputDir(Path projectRoot, Path outputDir)` | Prevents recursive export directly into project root except inside `projectRoot/dist/` (`#0820`). | `projectRoot`: normalized project dir<br>`outputDir`: normalized export dir | – | – |
| `static boolean verifyExportedPackage(Path distDir)` | Verifies exported standalone `dist/` directory integrity (\`game.vpak\`, launchers, POSIX exec flag) (`#0795`, `#0802`, `#0832`). | `distDir`: distribution output folder | true if required artifacts exist and archive opens cleanly | `IOException`: if reading archive fails |
| `static List<String> auditBuildGradleSync(String buildGradleText, String expectedVersion)` | Checks build.gradle for exact project version and all 6 LWJGL native module lines (`#0825`, `#0849`). | `buildGradleText`: full `build.gradle` content<br>`expectedVersion`: expected project version of `build.gradle` | list of missing checks (empty when fully synced) | – |
| `static String formatReleaseNotesFromCommits(List<String> commitSubjects)` | Groups commit subject lines into structured Release Notes sections (`feat:`, `fix:`, `docs:`) (`#0843`). | `commitSubjects`: raw commit subject lines | Markdown release notes string | – |
| `static Optional<String> checkUpdateManifestOfflineSafe(String manifestJson, String currentVersion)` | Parses optional offline-safe auto-updater JSON manifest without performing network I/O (`#0844`). | `manifestJson`: raw JSON or null/blank if offline<br>`currentVersion`: running game version | newer version tag if explicitly present and strictly higher | – |
| `static List<String> filterDemoEditionPaths(List<String> allPaths, Set<String> allowedChapters)` | Filters paths for \`--edition=demo\` builds keeping only allowed demo chapters (`#0792`). | `allPaths`: all archive paths<br>`allowedChapters`: demo chapter filename tokens | kept archive paths | – |
| `static List<Path> upgradeLegacyProjectWithBackups(Path projectRoot, Map<String, String> missingScreens)` | Upgrades legacy project folder backing up existing scripts cleanly before adding missing screens (`#0834`). | `projectRoot`: project root<br>`missingScreens`: map of relative screen path -&gt; default content to create if absent | list of newly created or backed-up files | `IOException`: if filesystem update fails |
| `static Set<String> listRelativeFiles(Path rootDir)` | Recursively collects regular file relative paths inside `rootDir` safely (`#0813`). | `rootDir`: project root directory | sorted set of Unix relative paths | `IOException`: if tree walk fails |

## `PaletteExtractor`

```text
final class PaletteExtractor
```

Dominante 5-Farben-Palette per Median-Cut und Ähnlichkeitssuche in OKLab (`#1283`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COLORS` | `int` | `5` | Farben je Palette. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> extract(PngImageCodec.Image image)` | Extrahiert die Palette aus den deckenden Pixeln, häufigste Farbe zuerst. | `image`: Bild | bis zu `{@value #COLORS}` Farben `#rrggbb` | – |
| `static double[] oklab(String hex)` | OKLab-Koordinaten einer Farbe. | `hex`: `#rrggbb` | L, a, b | – |
| `static List<String> rank(List<String> reference, Map<String, List<String>> candidates)` | Sortiert Kandidaten nach farblicher Nähe zur Referenz. | `reference`: Referenzpalette<br>`candidates`: Pfad zu Palette | Pfade, ähnlichste zuerst | – |
| `static void exportCharacter(Path file, String id, String displayName, List<String> palette)` | Schreibt die Palette als `Character`-Definition: erste Farbe als `color`, zweite als `outline_color`, alle Swatches als Kommentar. | `file`: Zielskript<br>`id`: Charakter-ID<br>`displayName`: Anzeigename<br>`palette`: Palette (nicht leer) | – | `IOException`: bei Schreibfehlern |

## `ParticleEditorPanel`

```text
final class ParticleEditorPanel
```

Modell des Partikel-Editors mit Modul-Stack (`#4844`): Module hinzufügen, umordnen, entfernen und parametrieren. Parameteränderungen wirken auf eine laufende Vorschau-Instanz in `VfxWorld`, ohne den Effekt neu zu starten. Für Parameter mit Live-Setter (`SPAWN_RATE.rate` über `setSpawnRate`, `INIT_COLOR.color` über `setTint`) geschieht das direkt; alle anderen Parameter melden `Applied#restartRequired()`, weil der Simulationsstand sonst nicht konsistent wäre. Die Reihenfolge der Stufen `SPAWN → INIT → UPDATE → RENDER` wird bei jeder Änderung geprüft. Noch nicht eingebaut: die grafische Studio-Ansicht. Dieses Modell ist die Grundlage für ein Panel mit Kurven-Editoren.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIVE_BUDGET_MILLIS` | `double` | `50.0` | Schwelle, unterhalb derer eine Parameteränderung als sofort wirksam gilt (Millisekunden). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleEditorPanel(VfxWorld world, EmitterAsset initial, long seed)` | Erzeugt das Panel und startet eine Vorschau-Instanz des Effekts. | `world`: CPU-Laufzeit für die Vorschau<br>`initial`: Ausgangs-Emitter<br>`seed`: Zufallsstartwert der Vorschau | `NullPointerException`: bei fehlenden Argumenten<br>`IllegalArgumentException`: bei ungültiger Stufenreihenfolge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int previewHandle()` | Liefert das Handle der Vorschau-Instanz. | – | Instanz-Handle | – |
| `List<VfxModule> modules()` | Liefert die aktuelle Modulliste in Stack-Reihenfolge. | – | unveränderliche Kopie | – |
| `int addModule(VfxModuleType type)` | Fügt ein Modul mit Standardparametern ein, nach allen Modulen gleicher oder früherer Stufe. | `type`: Modultyp | Index des eingefügten Moduls | – |
| `void removeModule(int index)` | Entfernt ein Modul. | `index`: Index im Stack | – | – |
| `void moveModule(int from, int to)` | Verschiebt ein Modul. Die Stufenreihenfolge muss danach gültig bleiben. | `from`: Quellindex<br>`to`: Zielindex | – | `IllegalArgumentException`: wenn die Stufenreihenfolge verletzt würde |
| `ParticleEditorPanel.Applied setParam(int index, String name, VfxParam value)` | Setzt einen Parameter eines Moduls und wendet ihn auf die laufende Vorschau an, wenn ein Live-Setter existiert. | `index`: Modulindex<br>`name`: Parametername<br>`value`: neuer Wert | Ergebnis mit Dauer der Anwendung | `IllegalArgumentException`: bei unbekanntem Parameter oder Typfehler |
| `EmitterAsset asset()` | Liefert den Emitter mit dem aktuellen Modul-Stack, etwa zum Speichern als `.kagvfx`. | – | neuer Emitter-Wert mit gleichem Kopf | – |

## `ParticleEditorPanel.Applied`

```text
static final record ParticleEditorPanel.Applied
```

Ergebnis einer Parameteränderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `liveApplied` | `boolean` | `true`, wenn die Änderung auf die laufende Vorschau angewendet wurde |
| `restartRequired` | `boolean` | `true`, wenn der Parameter nur über einen Neustart wirkt |
| `nanos` | `long` | Dauer der Anwendung in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Applied(boolean liveApplied, boolean restartRequired, long nanos)` | – | `liveApplied`<br>`restartRequired`<br>`nanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean liveApplied()` | – | – | – | – |
| `boolean restartRequired()` | – | – | – | – |
| `long nanos()` | – | – | – | – |

## `ParticlePresets`

```text
final class ParticlePresets
```

Mitgelieferte Partikel-Presets für den Editor (`#1328`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EmitterAsset snowGentle()` | Sanfter Schneefall. | – | Emitter `snow_gentle` | – |

## `PatchChainPlanner`

```text
final class PatchChainPlanner
```

Berechnet im Updater den Download-kleinsten Weg durch verfügbare `.vpatch`-Kanten (`#2843`). Jede Kante beschreibt einen Patch von einer Version zur nächsten bzw. direkt zu einer späteren Version (zusammengefasster Direkt-Patch). Die Kosten einer Kante sind ihre Download-Größe in Bytes. Der Algorithmus ist Dijkstra mit deterministischer Tie-Break-Reihenfolge (weniger Schritte, dann Versionsname). Ein Direkt-Patch wird gewählt, wenn er billiger ist als jede Kette über Zwischenversionen; das Zusammensetzen der Patch-Bytes selbst übernimmt `VpakDeltaPatcher` und ist hier nicht enthalten. Zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<PatchChainPlanner.Plan> plan(Collection<PatchChainPlanner.Edge> edges, String from, String to)` | Sucht den Pfad mit minimaler Gesamtgröße von `from` nach `to`. | `edges`: verfügbare Patch-Kanten<br>`from`: installierte Version<br>`to`: Zielversion | bester Pfad oder leer, wenn keiner existiert | `ArithmeticException`: wenn die Summe der Kosten einen `long` überläuft |

## `PatchChainPlanner.Edge`

```text
static final record PatchChainPlanner.Edge
```

Gerichtete Patch-Kante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Ausgangsversion |
| `to` | `String` | Zielversion |
| `bytes` | `long` | Download-Größe des Patches in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, long bytes)` | Validiert die Kante. | `from`<br>`to`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `long bytes()` | – | – | – | – |

## `PatchChainPlanner.Plan`

```text
static final record PatchChainPlanner.Plan
```

Gefundener Patch-Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `versions` | `List<String>` | Versionen entlang des Pfads, Start zuerst |
| `totalBytes` | `long` | Summe der Download-Größen aller Kanten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(List<String> versions, long totalBytes)` | Erzeugt einen unveränderlichen Plan. | `versions`<br>`totalBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int hops()` | Anzahl der anzuwendenden Patches. | – | Anzahl der Kanten im Pfad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> versions()` | – | – | – | – |
| `long totalBytes()` | – | – | – | – |

## `PerformanceBenchmarkRunner`

```text
final class PerformanceBenchmarkRunner
```

Deterministic micro-benchmark runner measuring core KAGAYAKI subsystem throughput for regression tracking and generating `docs/BENCHMARKS.md` (`#0947`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerformanceBenchmarkRunner()` | Creates a new `PerformanceBenchmarkRunner`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PerformanceBenchmarkRunner.BenchmarkSuiteReport runAll()` | Executes all reproducible KAGAYAKI micro-benchmarks and returns the structured report. | – | measured `BenchmarkSuiteReport` | – |
| `String formatMarkdown(PerformanceBenchmarkRunner.BenchmarkSuiteReport report)` | Formats a `BenchmarkSuiteReport` into Markdown suitable for `docs/BENCHMARKS.md`. | `report`: benchmark report to format (must not be `null`) | formatted Markdown report | – |
| `void writeMarkdown(Path outputPath, PerformanceBenchmarkRunner.BenchmarkSuiteReport report)` | Writes the formatted benchmark Markdown report to `outputPath`. | `outputPath`: target Markdown file path (must not be `null`)<br>`report`: benchmark suite report (must not be `null`) | – | `IOException`: if creating directories or writing fails |
| `static void main(String[] args)` | CLI entrypoint executing benchmarks and writing `docs/BENCHMARKS.md` (or a custom path). | `args`: optional first argument overriding destination Markdown file path | – | `IOException`: if writing the report fails |

## `PerformanceBenchmarkRunner.BenchmarkMetric`

```text
static final record PerformanceBenchmarkRunner.BenchmarkMetric
```

Single measured benchmark metric entry.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | descriptive benchmark identifier |
| `iterations` | `int` | measured loop count |
| `totalNanos` | `long` | total elapsed nanoseconds over the measured iterations |
| `avgMicros` | `double` | average latency per iteration in microseconds |
| `opsPerSecond` | `double` | throughput in operations per second |
| `notes` | `String` | workload context description |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BenchmarkMetric(String name, int iterations, long totalNanos, double avgMicros, double opsPerSecond, String notes)` | Validates non-negative counts and finite timings. | `name`<br>`iterations`<br>`totalNanos`<br>`avgMicros`<br>`opsPerSecond`<br>`notes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `long totalNanos()` | – | – | – | – |
| `double avgMicros()` | – | – | – | – |
| `double opsPerSecond()` | – | – | – | – |
| `String notes()` | – | – | – | – |

## `PerformanceBenchmarkRunner.BenchmarkSuiteReport`

```text
static final record PerformanceBenchmarkRunner.BenchmarkSuiteReport
```

Aggregated benchmark suite execution report with host environment metadata.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `engineVersion` | `String` | KAGAYAKI engine version string |
| `javaVersion` | `String` | JVM runtime version |
| `osName` | `String` | operating system name |
| `osArch` | `String` | processor architecture |
| `metrics` | `List<PerformanceBenchmarkRunner.BenchmarkMetric>` | ordered immutable list of benchmark metrics |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BenchmarkSuiteReport(String engineVersion, String javaVersion, String osName, String osArch, List<PerformanceBenchmarkRunner.BenchmarkMetric> metrics)` | Enforces non-null metadata and immutable metric list. | `engineVersion`<br>`javaVersion`<br>`osName`<br>`osArch`<br>`metrics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String engineVersion()` | – | – | – | – |
| `String javaVersion()` | – | – | – | – |
| `String osName()` | – | – | – | – |
| `String osArch()` | – | – | – | – |
| `List<PerformanceBenchmarkRunner.BenchmarkMetric> metrics()` | – | – | – | – |

## `PerformanceBudgetGate`

```text
final class PerformanceBudgetGate
```

CI-Performance-Budget-Gate (`#3232`, Messbasis `#3231`): liest das JMH-JSON-Profil (`./gradlew jmh`), vergleicht jede Messung mit einer gespeicherten Baseline und markiert Einbrüche über `DEFAULT_THRESHOLD_PERCENT` Prozent als Fehler (Exit-Code `EXIT_REGRESSION`). Verglichen werden die Primärmetrik (Zeit je Operation bzw. Durchsatz, Richtung je nach JMH-Modus) und, falls in der Baseline vorhanden, die Allokationsrate `gc.alloc.rate.norm` (Bytes je Operation; Wachstum um mehr als die Schwelle und mehr als `ALLOCATION_NOISE_FLOOR_BYTES`). Fehlt eine Baseline-Messung im aktuellen Profil, schlägt das Gate ebenfalls fehl. Eine Baseline gilt nur für die Umgebung, auf der sie aufgenommen wurde (`environment()`); bei abweichender Umgebung wird der Vergleich ohne Fehler übersprungen, außer `strict` ist gesetzt. Die „Varianz“ eines Profils ist die relative Standardabweichung (Variationskoeffizient in Prozent) der Iterationsmesswerte über alle Forks; `varianceViolations(List, double)` prüft sie gegen `MAX_VARIANCE_PERCENT`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASELINE_SCHEMA` | `String` | `"kagayaki.perf-baseline/v1"` | Kennung des Baseline-Formats. |
| `DEFAULT_THRESHOLD_PERCENT` | `double` | `5.0` | Standard-Schwelle für Regressionen in Prozent. |
| `MAX_VARIANCE_PERCENT` | `double` | `3.0` | Höchste zulässige relative Standardabweichung eines Profils in Prozent. |
| `ALLOCATION_NOISE_FLOOR_BYTES` | `double` | `1024.0` | Absoluter Mindestzuwachs in Bytes je Operation, ab dem eine Allokationsregression zählt (die gemessene Rate schwankt bei kleinen Allokationen um mehrere hundert Bytes, ohne dass sich der Code geändert hat). |
| `EXIT_REGRESSION` | `int` | `2` | Exit-Code: Regression oder Varianzverletzung. |
| `EXIT_USAGE` | `int` | `1` | Exit-Code: falsche Aufrufargumente oder unlesbare Dateien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String environment()` | Beschreibt die laufende Umgebung für Baselines. | – | `os.name/os.arch/<Kerne> cores/java <Feature-Version>` | – |
| `static List<PerformanceBudgetGate.Measurement> parseJmh(String json)` | Liest ein JMH-JSON-Profil. | `json`: Inhalt von `-rf json` | Messungen in Dateireihenfolge | `IllegalArgumentException`: wenn das JSON kein JMH-Profil ist |
| `static List<PerformanceBudgetGate.Measurement> parseJmh(Path file)` | Liest ein JMH-JSON-Profil aus einer Datei. | `file`: Profildatei | Messungen | `IOException`: bei Lesefehlern |
| `static List<String> varianceViolations(List<PerformanceBudgetGate.Measurement> measurements, double maxPercent)` | Liefert alle Messungen, deren relative Standardabweichung die Grenze erreicht oder überschreitet. | `measurements`: Messungen<br>`maxPercent`: Grenze in Prozent | lesbare Meldungen (leer = alle unter der Grenze) | – |
| `static String baselineJson(List<PerformanceBudgetGate.Measurement> measurements, String environment, double thresholdPercent)` | Erzeugt das JSON einer Baseline aus einem Profil. | `measurements`: Messungen<br>`environment`: Aufnahmeumgebung<br>`thresholdPercent`: Schwelle in Prozent | JSON-Text | – |
| `static PerformanceBudgetGate.Baseline parseBaseline(String json)` | Liest eine Baseline. | `json`: Baseline-JSON | Baseline | `IllegalArgumentException`: bei falschem Schema |
| `static PerformanceBudgetGate.Verdict compare(List<PerformanceBudgetGate.Measurement> current, PerformanceBudgetGate.Baseline baseline, String environment, boolean strict)` | Vergleicht ein Profil mit der Baseline. | `current`: aktuelle Messungen<br>`baseline`: Baseline<br>`environment`: aktuelle Umgebung (siehe `environment()`)<br>`strict`: `true`: auch bei fremder Umgebung vergleichen | Urteil | – |
| `static String describe(PerformanceBudgetGate.Verdict verdict)` | Formatiert ein Urteil für die Konsole. | `verdict`: Urteil | mehrzeiliger Bericht | – |
| `static int runCli(String[] args, PrintStream out)` | Kommandozeile: `compare <profil.json> <baseline.json> [--strict]`, `update <profil.json> <baseline.json>` oder `variance <profil.json>`. | `args`: Argumente<br>`out`: Ausgabe | Exit-Code (`0`, `EXIT_USAGE` oder `EXIT_REGRESSION`) | – |
| `static void main(String[] args)` | Einstiegspunkt für Gradle (`perfGate`). | `args`: siehe `runCli(String[], PrintStream)` | – | – |

## `PerformanceBudgetGate.Baseline`

```text
static final record PerformanceBudgetGate.Baseline
```

Gespeicherte Baseline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `environment` | `String` | Aufnahmeumgebung |
| `thresholdPercent` | `double` | Regressionsschwelle in Prozent |
| `entries` | `SortedMap<String, PerformanceBudgetGate.Measurement>` | Messwerte je Benchmark-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Baseline(String environment, double thresholdPercent, SortedMap<String, PerformanceBudgetGate.Measurement> entries)` | Kopiert die Einträge unveränderlich. | `environment`<br>`thresholdPercent`<br>`entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String environment()` | – | – | – | – |
| `double thresholdPercent()` | – | – | – | – |
| `SortedMap<String, PerformanceBudgetGate.Measurement> entries()` | – | – | – | – |

## `PerformanceBudgetGate.Finding`

```text
static final record PerformanceBudgetGate.Finding
```

Befund zu einer Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `benchmark` | `String` | Benchmark-Name |
| `status` | `PerformanceBudgetGate.Status` | Ergebnis |
| `baselineScore` | `double` | Baseline-Wert |
| `currentScore` | `double` | aktueller Wert (`Double#NaN` bei `Status#MISSING`) |
| `regressionPercent` | `double` | Verschlechterung in Prozent (negativ = besser) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String benchmark, PerformanceBudgetGate.Status status, double baselineScore, double currentScore, double regressionPercent)` | – | `benchmark`<br>`status`<br>`baselineScore`<br>`currentScore`<br>`regressionPercent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean failing()` | Gibt an, ob der Befund das Gate fehlschlagen lässt. | – | `true` bei Regression, Allokationsregression oder fehlender Messung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String benchmark()` | – | – | – | – |
| `PerformanceBudgetGate.Status status()` | – | – | – | – |
| `double baselineScore()` | – | – | – | – |
| `double currentScore()` | – | – | – | – |
| `double regressionPercent()` | – | – | – | – |

## `PerformanceBudgetGate.Measurement`

```text
static final record PerformanceBudgetGate.Measurement
```

Eine Messung aus dem JMH-Profil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `benchmark` | `String` | vollqualifizierter Benchmark-Name |
| `mode` | `String` | JMH-Modus (`avgt`, `thrpt`, `sample`, `ss`) |
| `unit` | `String` | Einheit der Primärmetrik |
| `score` | `double` | Mittelwert der Primärmetrik |
| `relativeStdDevPercent` | `double` | relative Standardabweichung der Iterationswerte in Prozent |
| `allocBytesPerOp` | `double` | Allokation in Bytes je Operation oder `Double#NaN` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Measurement(String benchmark, String mode, String unit, double score, double relativeStdDevPercent, double allocBytesPerOp)` | Prüft Pflichtfelder. | `benchmark`<br>`mode`<br>`unit`<br>`score`<br>`relativeStdDevPercent`<br>`allocBytesPerOp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean higherIsBetter()` | Gibt an, ob ein höherer Wert besser ist. | – | `true` bei Durchsatz-Modi | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String benchmark()` | – | – | – | – |
| `String mode()` | – | – | – | – |
| `String unit()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `double relativeStdDevPercent()` | – | – | – | – |
| `double allocBytesPerOp()` | – | – | – | – |

## `PerformanceBudgetGate.Status`

```text
static final enum PerformanceBudgetGate.Status
```

Ergebnis eines Einzelvergleichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Innerhalb des Budgets. |
| `IMPROVED` | Schneller als die Baseline (informativ). |
| `REGRESSION` | Zeit/Durchsatz verschlechtert sich um mehr als die Schwelle. |
| `ALLOCATION_REGRESSION` | Allokationsrate wächst um mehr als die Schwelle. |
| `MISSING` | Benchmark der Baseline fehlt im Profil. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PerformanceBudgetGate.Status[] values()` | – | – | – | – |
| `static PerformanceBudgetGate.Status valueOf(String name)` | – | `name` | – | – |

## `PerformanceBudgetGate.Verdict`

```text
static final record PerformanceBudgetGate.Verdict
```

Gesamturteil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `findings` | `List<PerformanceBudgetGate.Finding>` | Befunde je Baseline-Eintrag |
| `skipped` | `boolean` | `true`, wenn der Vergleich wegen fremder Umgebung übersprungen wurde |
| `note` | `String` | Hinweistext bei `skipped`, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verdict(List<PerformanceBudgetGate.Finding> findings, boolean skipped, String note)` | Kopiert die Befunde unveränderlich. | `findings`<br>`skipped`<br>`note` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Gibt an, ob das Gate besteht. | – | `true`, wenn übersprungen oder kein Befund fehlschlägt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PerformanceBudgetGate.Finding> findings()` | – | – | – | – |
| `boolean skipped()` | – | – | – | – |
| `String note()` | – | – | – | – |

## `PlatformCodecHints`

```text
final class PlatformCodecHints
```

Kontextbezogene Plattformhinweise für Videoreferenzen im vJava-Quelltext (`#5572`). Erkannt werden Dateinamen in String-Literalen, deren Endung im Browser nicht zuverlässig abspielbar ist (`.mkv`, `.avi`, `.wmv`, `.flv`, `.mov`). Die Prüfung ist eine textuelle Heuristik: sie kennt weder den Codec innerhalb des Containers noch die Zielplattform im Detail.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PlatformCodecHints.Hint> scanSource(String fileName, String source)` | Sucht nicht webfähige Videoreferenzen in einem Quelltext. | `fileName`: Anzeigename der Datei für die Hinweise<br>`source`: vollständiger Quelltext | Hinweise in Zeilenreihenfolge, leer wenn keine Referenz gefunden wurde | – |

## `PlatformCodecHints.Hint`

```text
static final record PlatformCodecHints.Hint
```

Hinweis zu einer Fundstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Anzeigename der Datei |
| `line` | `int` | Zeilennummer ab 1 |
| `extension` | `String` | gefundene Dateiendung |
| `message` | `String` | Hinweistext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hint(String file, int line, String extension, String message)` | – | `file`<br>`line`<br>`extension`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String extension()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `PlatformProfileResolver`

```text
final class PlatformProfileResolver
```

Löst vererbbare Plattformprofile aus `profiles/*.toml` auf (`#5584`). Jede Datei enthält Zeilen der Form `schluessel = "wert"`; Leerzeilen und `#`-Kommentare sind erlaubt. Der optionale Schlüssel `extends` nennt ein Basisprofil im selben Verzeichnis. Das Profil übernimmt dessen Werte und überschreibt nur die eigenen Schlüssel. Zyklen, fehlende Basisprofile und ungültige Zeilen werden mit einer `IOException` abgewiesen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROFILE_DIR` | `String` | `"profiles"` | Verzeichnis der Profildateien relativ zur Projektwurzel. |
| `EXTENDS_KEY` | `String` | `"extends"` | Schlüssel, der das Basisprofil nennt; wird nicht in die Effektivwerte übernommen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformProfileResolver(Path projectRoot)` | Erzeugt einen Auflöser für ein Projekt. | `projectRoot`: Projektwurzel, unterhalb derer `profiles/` liegt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, String> resolve(String profile)` | Liefert die Effektivwerte eines Profils einschließlich aller geerbten Schlüssel. | `profile`: Profilname ohne Dateiendung, z. B. `steamdeck` | unveränderliche Werte ohne `extends` | `IOException`: bei fehlendem Profil, Zyklus, ungültigem Namen oder ungültiger Zeile |

## `PlatformScreenshotGallery`

```text
final class PlatformScreenshotGallery
```

Plattformvergleichs-Galerie für eine Szene (`#5570`). Sie hält die Screenshots derselben Szene je Plattform, schaltet zwischen ihnen um und berechnet ein Differenzbild. Ein Szenenordner enthält je Plattform eine Datei `<plattform>.png`. Die Galerie ist das Modell hinter der Oberfläche; eine Anzeige in der Studio-Oberfläche ist hier nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformScreenshotGallery(String scene, List<PlatformScreenshotGallery.Shot> shots)` | Erzeugt eine Galerie. | `scene`: Szenenname<br>`shots`: Screenshots in Anzeigereihenfolge; mindestens einer, Plattformnamen eindeutig, gleiche Größe | `IllegalArgumentException`: bei leerer Liste, doppelter Plattform oder abweichender Bildgröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformScreenshotGallery load(Path sceneDir)` | Lädt alle `<plattform>.png` eines Szenenordners in alphabetischer Reihenfolge. | `sceneDir`: Ordner der Szene | Galerie mit der Szene als Name | `IOException`: bei Lesefehlern oder ungültigen PNG-Dateien |
| `String scene()` | Szenenname. | – | Name der Szene | – |
| `List<String> platforms()` | Plattformen in Anzeigereihenfolge. | – | unveränderliche Liste der Plattformnamen | – |
| `PlatformScreenshotGallery.Shot selected()` | Aktuell angezeigter Screenshot. | – | ausgewählter Screenshot | – |
| `PlatformScreenshotGallery.Shot select(String platform)` | Wählt eine Plattform aus. | `platform`: Plattformname | ausgewählter Screenshot | `IllegalArgumentException`: wenn die Plattform nicht in der Galerie liegt |
| `PlatformScreenshotGallery.Shot next()` | Schaltet zur nächsten Plattform weiter; nach der letzten folgt wieder die erste. | – | neu ausgewählter Screenshot | – |
| `PngImageCodec.Image difference(String first, String second)` | Differenzbild zweier Plattformen: unterschiedliche Pixel rot, gleiche schwarz, jeweils undurchsichtig. | `first`: erste Plattform<br>`second`: zweite Plattform | Differenzbild in derselben Größe | `IllegalArgumentException`: wenn eine Plattform unbekannt ist |
| `int differingPixels(String first, String second)` | Anzahl der Pixel, die sich zwischen zwei Plattformen unterscheiden. | `first`: erste Plattform<br>`second`: zweite Plattform | Anzahl unterschiedlicher Pixel | `IllegalArgumentException`: wenn eine Plattform unbekannt ist |

## `PlatformScreenshotGallery.Shot`

```text
static final record PlatformScreenshotGallery.Shot
```

Screenshot einer Plattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platform` | `String` | Plattformname |
| `image` | `PngImageCodec.Image` | Pixeldaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shot(String platform, PngImageCodec.Image image)` | Prüft die Angaben. | `platform`: Plattformname, nicht leer<br>`image`: Pixeldaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String platform()` | – | – | – | – |
| `PngImageCodec.Image image()` | – | – | – | – |

## `PlatformSimulator`

```text
final class PlatformSimulator
```

Bildet die Grenzen eines Zielprofils auf dem Desktop ab (`#5485`): Fenstergröße, Safe-Area sowie Warnungen zu Thread-Nutzung in Java-Blöcken und zu großen Texturen. Die Thread-Prüfung ist textbasiert; Texturlimit und Single-Thread werden nur gemeldet, nicht erzwungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> analyze(TargetProfile profile, VJavaAst.ProjectAst project, Path root)` | Sammelt die Warnungen eines Projekts für ein Profil. | `profile`: Zielprofil<br>`project`: Projekt-AST oder `null`, wenn das Projekt nicht parsebar ist<br>`root`: Projektwurzel | Warnungen | – |
| `static SafeAreaProvider safeArea(TargetProfile profile)` | Safe-Area-Anbieter für den logischen Canvas 1920×1080. | `profile`: Zielprofil | Anbieter | – |
| `static int[] windowSize(TargetProfile profile, int maxWidth, int maxHeight)` | Fenstergröße im Seitenverhältnis des Profils, höchstens in den Grenzen und nie größer als das Gerät. | `profile`: Zielprofil<br>`maxWidth`: größte Breite<br>`maxHeight`: größte Höhe | `{Breite, Höhe}` | – |

## `PlatformSmokeRunner`

```text
final class PlatformSmokeRunner
```

Plattform-Smoke-Test (`#5447`): führt Boot (Starterprojekt anlegen und Deskriptor laden), Szene laden (Skript-Lint ohne Fehler) und Speichern (Save-Slot schreiben und zurücklesen) headless aus. Das Gesamtbudget beträgt `BUDGET` (60 s); überschreitet ein Schritt es, scheitert der Lauf mit Exitcode `1`. Jeder Schritt läuft auf einem Daemon-Thread, damit ein hängender Schritt den Prozess nicht blockiert. Ein headless Boot startet kein Fenster und keine OpenGL-Kontexte; das ist Aufgabe der GPU-Tests.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUDGET` | `Duration` | – | Gesamtbudget eines Smoke-Laufs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformSmokeRunner.Report run(List<PlatformSmokeRunner.Step> steps, Duration budget)` | Führt Schritte nacheinander mit einem gemeinsamen Zeitbudget aus; der erste Fehler beendet den Lauf. | `steps`: Schritte<br>`budget`: Gesamtbudget | Ergebnis | – |
| `static List<PlatformSmokeRunner.Step> defaultSteps(Path workDir)` | Liefert die drei Standardschritte Boot, Szene laden und Speichern in einem Arbeitsverzeichnis. | `workDir`: leeres oder neu anzulegendes Arbeitsverzeichnis | Schritte | – |
| `static void main(String[] args)` | Startet den Smoke-Lauf in einem frischen Temp-Verzeichnis und beendet den Prozess mit dem Ergebnis. | `args`: nicht verwendet | – | `IOException`: wenn das Arbeitsverzeichnis nicht angelegt werden kann |

## `PlatformSmokeRunner.Report`

```text
static final record PlatformSmokeRunner.Report
```

Gesamtergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `os` | `String` | Betriebssystem laut `os.name` |
| `passed` | `boolean` | `true`, wenn alle Schritte bestanden |
| `steps` | `List<PlatformSmokeRunner.StepResult>` | Ergebnisse in Ausführungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String os, boolean passed, List<PlatformSmokeRunner.StepResult> steps)` | – | `os`<br>`passed`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String os()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `List<PlatformSmokeRunner.StepResult> steps()` | – | – | – | – |

## `PlatformSmokeRunner.Step`

```text
static final record PlatformSmokeRunner.Step
```

Ein benannter Schritt des Smoke-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Schrittname |
| `action` | `Callable<String>` | Aktion, liefert eine Detailzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String name, Callable<String> action)` | – | `name`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Callable<String> action()` | – | – | – | – |

## `PlatformSmokeRunner.StepResult`

```text
static final record PlatformSmokeRunner.StepResult
```

Ergebnis eines Schritts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Schrittname |
| `passed` | `boolean` | `true`, wenn der Schritt innerhalb des Budgets fehlerfrei endete |
| `millis` | `long` | Laufzeit in Millisekunden |
| `detail` | `String` | Detailzeile bzw. Fehlerbeschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StepResult(String name, boolean passed, long millis, String detail)` | – | `name`<br>`passed`<br>`millis`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `long millis()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `PlaythroughBudgetCheck`

```text
final class PlaythroughBudgetCheck
```

Performance-Budget-Gatekeeper (`#1326`): spielt das Projekt automatisch durch und prüft gegen `perf-budget.json` (`maxFrameMillisP99`, `maxDrawCalls`, `maxVramBytes`). Ohne GPU sind die Messgrößen: Frame-Zeit = Dauer eines Laufzeitschritts, Draw-Calls = sichtbare Szenenknoten sichtbarer Ebenen plus Dialog- bzw. Menübox (deterministisch), VRAM = Summe `Breite × Höhe × 4` aller PNG-Dateien des Projekts.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"perf-budget.json"` | Dateiname des Budgets. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlaythroughBudgetCheck.Budget parse(String json)` | Liest ein Budget. | `json`: Text der Datei | Budget | `IllegalArgumentException`: bei ungültigem JSON |
| `static PlaythroughBudgetCheck.Result check(Path projectDir)` | Spielt das Projekt durch (bei Menüs immer die erste wählbare Option) und bewertet es. | `projectDir`: Projektordner mit `{@value #FILE_NAME}` | Ergebnis | `IOException`: wenn Budget oder Projekt nicht lesbar sind |
| `static PlaythroughBudgetCheck.Result evaluate(PlaythroughBudgetCheck.Budget budget, PlaythroughBudgetCheck.Measured measured, boolean complete)` | Vergleicht eine Messung mit dem Budget. | `budget`: Budget<br>`measured`: Messung<br>`complete`: ob der Durchlauf das Ende erreichte | Ergebnis | – |
| `static int run(Path projectDir, PrintStream out, PrintStream err)` | CLI: Exit-Code 0 = bestanden, 1 = Budget verletzt, 2 = Fehler. | `projectDir`: Projektordner<br>`out`: Ausgabe<br>`err`: Fehlerausgabe | Exit-Code | – |

## `PlaythroughBudgetCheck.Budget`

```text
static final record PlaythroughBudgetCheck.Budget
```

Budget; `Double#MAX_VALUE` bzw. `Long#MAX_VALUE` bedeutet unbegrenzt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxFrameMillisP99` | `double` | Frame-Zeit p99 in Millisekunden |
| `maxDrawCalls` | `long` | Draw-Calls je Frame |
| `maxVramBytes` | `long` | VRAM in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Budget(double maxFrameMillisP99, long maxDrawCalls, long maxVramBytes)` | – | `maxFrameMillisP99`<br>`maxDrawCalls`<br>`maxVramBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double maxFrameMillisP99()` | – | – | – | – |
| `long maxDrawCalls()` | – | – | – | – |
| `long maxVramBytes()` | – | – | – | – |

## `PlaythroughBudgetCheck.Measured`

```text
static final record PlaythroughBudgetCheck.Measured
```

Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameMillisP99` | `double` | p99 der Frame-Zeit |
| `maxDrawCalls` | `long` | Maximum der Draw-Calls |
| `vramBytes` | `long` | geschätzter VRAM |
| `frames` | `int` | Anzahl Messpunkte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Measured(double frameMillisP99, long maxDrawCalls, long vramBytes, int frames)` | – | `frameMillisP99`<br>`maxDrawCalls`<br>`vramBytes`<br>`frames` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double frameMillisP99()` | – | – | – | – |
| `long maxDrawCalls()` | – | – | – | – |
| `long vramBytes()` | – | – | – | – |
| `int frames()` | – | – | – | – |

## `PlaythroughBudgetCheck.Result`

```text
static final record PlaythroughBudgetCheck.Result
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `measured` | `PlaythroughBudgetCheck.Measured` | Messung |
| `violations` | `List<String>` | Verstöße; leer = bestanden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(PlaythroughBudgetCheck.Measured measured, List<String> violations)` | – | `measured`<br>`violations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Meldet, ob alle Budgets eingehalten sind. | – | `true` ohne Verstoß | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PlaythroughBudgetCheck.Measured measured()` | – | – | – | – |
| `List<String> violations()` | – | – | – | – |

## `PluginIssueReporter`

```text
final class PluginIssueReporter
```

Fehlerbericht-Assistent für das Plugin (`#5397`): stellt aus Versionen, Server-Status und Logs eine vorbefüllte Issue-Vorlage als Markdown zusammen. Quelltexte werden nur aufgenommen, wenn der Nutzer ausdrücklich zustimmt (`sourceConsent`). Im Log wird das Benutzerverzeichnis durch `~` ersetzt. Der Bericht öffnet nicht selbst einen Browser; das Öffnen der Vorlage bleibt Aufgabe der aufrufenden Oberfläche.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LOG_LINES` | `int` | `200` | Maximale Anzahl übernommener Logzeilen (die letzten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(PluginIssueReporter.Input input, boolean sourceConsent, String homeDir)` | Erzeugt die Issue-Vorlage. | `input`: Eingabedaten<br>`sourceConsent`: `true`, wenn der Nutzer den Quelltext ausdrücklich freigegeben hat<br>`homeDir`: Benutzerverzeichnis, das im Log durch `~` ersetzt wird | Markdown-Text der Vorlage | – |

## `PluginIssueReporter.Input`

```text
static final record PluginIssueReporter.Input
```

Eingabedaten des Berichts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginVersion` | `String` | Version des Plugins |
| `ideVersion` | `String` | Version der IDE bzw. des Editors |
| `javaVersion` | `String` | Laufzeitversion der Java-Umgebung |
| `serverStatus` | `String` | Kurzbeschreibung des Language-Servers |
| `logLines` | `List<String>` | Logzeilen in Reihenfolge |
| `sourceExcerpt` | `String` | Quelltextausschnitt, nur bei Zustimmung verwendet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Input(String pluginVersion, String ideVersion, String javaVersion, String serverStatus, List<String> logLines, String sourceExcerpt)` | Validiert die Eingaben und kopiert die Logzeilen. | `pluginVersion`: Plugin-Version<br>`ideVersion`: IDE-Version<br>`javaVersion`: Java-Version<br>`serverStatus`: Server-Status<br>`logLines`: Logzeilen<br>`sourceExcerpt`: Quelltextausschnitt | `NullPointerException`: bei `null`-Pflichtfeldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginVersion()` | – | – | – | – |
| `String ideVersion()` | – | – | – | – |
| `String javaVersion()` | – | – | – | – |
| `String serverStatus()` | – | – | – | – |
| `List<String> logLines()` | – | – | – | – |
| `String sourceExcerpt()` | – | – | – | – |

## `PngAssetImporter`

```text
final class PngAssetImporter implements AssetImporter
```

Importer `kagayaki.texture.png` (`#5646`): dekodiert PNG-Dateien über `PngImageCodec` (ohne `java.awt`/`javax.imageio`) und legt RGBA-Pixel als `{@value #ARTIFACT}` sowie die Größe als `{@value #SIZE_ARTIFACT}` ab. Defekte Dateien werden als `IllegalArgumentException` gemeldet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.texture.png"` | Stabile Importer-ID. |
| `ARTIFACT` | `String` | `"texture.rgba"` | Artefaktname der RGBA-Pixel. |
| `SIZE_ARTIFACT` | `String` | `"texture.size"` | Artefaktname der Bildgröße im Format `BREITExHÖHE`. |
| `VERSION` | `int` | `1` | Aktuelle Importer-Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PngAssetImporter()` | Erzeugt den Importer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `PngImageCodec`

```text
final class PngImageCodec
```

Minimaler, deterministischer PNG-Kodierer/-Dekodierer in reinem Java (ohne `javax.imageio`) für Golden-Images der Bildregression (`#3226`). Schreibt 8-Bit-RGBA ohne Interlacing mit Filter `Up`/`None` und festen Deflate-Parametern (bit-identische Ausgabe bei gleichem Inhalt, keine Zeitstempel-Chunks). Liest 8-Bit-Graustufen, Graustufen+Alpha, RGB und RGBA ohne Interlacing mit allen fünf Zeilenfiltern.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(PngImageCodec.Image image)` | Kodiert ein Bild als PNG. | `image`: Bild | PNG-Bytes | – |
| `static PngImageCodec.Image decode(byte[] png)` | Dekodiert ein PNG (8 Bit, ohne Interlacing, ohne Palette). | `png`: PNG-Bytes | RGBA8-Bild | `IOException`: bei ungültigem oder nicht unterstütztem PNG |

## `PngImageCodec.Image`

```text
static final record PngImageCodec.Image
```

Ein RGBA8-Bild, Zeile 0 = oben.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `rgba` | `byte[]` | `width · height · 4` Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Image(int width, int height, byte[] rgba)` | Validiert und kopiert die Pixel. | `width`: Breite<br>`height`: Höhe<br>`rgba`: Pixel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] rgba()` | Pixel als Kopie. | – | RGBA8-Bytes | – |
| `int channel(int x, int y, int channel)` | Kanalwert eines Pixels. | `x`: Spalte<br>`y`: Zeile (0 = oben)<br>`channel`: Kanal 0..3 | Wert 0..255 | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `PoPotBridge`

```text
final class PoPotBridge
```

GNU-Gettext-PO/POT-Brücke mit `msgctxt`, `msgid_plural` und `msgstr[n]` (`#2645`). Schreibt und liest Einträge verlustfrei im PO-Format (UTF-8, Escapes `\\ \" \n \t \r`, mehrzeilige Strings als Fortsetzungszeilen). Der Header enthält die gettext-Formel für `Plural-Forms` je Sprache. Die Indizes der `msgstr[n]` folgen der gettext-Formel und nicht der CLDR-Kategorienreihenfolge. Unterstützt sind `de`, `en` (2 Formen), `pl`, `ru` (3 Formen) und `ar` (6 Formen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoPotBridge()` | Erstellt eine `PoPotBridge`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int pluralFormCount(String language)` | Liefert die Anzahl der Pluralformen (`nplurals`) einer Sprache. | `language`: Sprachkürzel (z. B. `de`) | Anzahl der Pluralformen | `IllegalArgumentException`: wenn die Sprache nicht unterstützt wird |
| `static String pluralFormsHeader(String language)` | Liefert die `Plural-Forms`-Kopfzeile einer Sprache. | `language`: Sprachkürzel | z. B. `nplurals=2; plural=(n != 1);` | `IllegalArgumentException`: wenn die Sprache nicht unterstützt wird |
| `static String write(List<PoPotBridge.PoEntry> entries, String language)` | Schreibt eine PO-Datei (oder POT-Vorlage, wenn `language` `null` ist). | `entries`: Einträge in Ausgabereihenfolge<br>`language`: Sprachkürzel oder `null` für POT | PO-Text mit UTF-8-Header | `NullPointerException`: wenn `entries` `null` ist<br>`IllegalArgumentException`: wenn ein Pluraleintrag nicht `nplurals` Formen hat |
| `static List<PoPotBridge.PoEntry> parse(String poText)` | Liest PO-Text in Einträge. Der Header-Eintrag (`msgid ""` ohne `msgctxt`) wird übersprungen. | `poText`: PO-Text | Einträge in Dateireihenfolge | `NullPointerException`: wenn `poText` `null` ist<br>`IllegalArgumentException`: bei Syntaxfehlern mit 1-basierter Zeilennummer |

## `PoPotBridge.PoEntry`

```text
static final record PoPotBridge.PoEntry
```

Ein PO-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `msgctxt` | `String` | Kontext (`msgctxt`) oder `null` |
| `msgid` | `String` | Quelltext |
| `msgidPlural` | `String` | Pluralquelltext oder `null` für Einzelformen |
| `msgstr` | `List<String>` | Übersetzungen: eine Form oder `nplurals` Formen bei Plural |
| `translatorComment` | `String` | Übersetzerkommentar (`#`-Zeilen, `\n` getrennt) oder `""` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoEntry(String msgctxt, String msgid, String msgidPlural, List<String> msgstr, String translatorComment)` | Prüft Pflichtfelder und kopiert die Übersetzungsliste. | `msgctxt`: Kontext oder `null`<br>`msgid`: Quelltext<br>`msgidPlural`: Pluralquelltext oder `null`<br>`msgstr`: Übersetzungen<br>`translatorComment`: Kommentar | `NullPointerException`: wenn `msgid`, `msgstr` oder `translatorComment` `null` ist<br>`IllegalArgumentException`: wenn `msgstr` leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String msgctxt()` | – | – | – | – |
| `String msgid()` | – | – | – | – |
| `String msgidPlural()` | – | – | – | – |
| `List<String> msgstr()` | – | – | – | – |
| `String translatorComment()` | – | – | – | – |

## `PortabilityDashboard`

```text
final class PortabilityDashboard
```

Datenmodell des Portabilitäts-Dashboards (`#5545`). Je Zielplattform hält es den Status des letzten Builds, die Testergebnisse und die offenen Befunde des `PortabilityLinter`. Jeder Build scannt den Quellbaum neu, so dass die Befunde dem aktuellen Stand entsprechen. Jeder Befund verweist über eine `SourceLink` auf seine Quellzeile. Die Anzeige im Studio ist nicht Teil dieser Klasse; `render(Snapshot)` liefert die Textdarstellung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortabilityDashboard()` | Erzeugt ein leeres Dashboard ohne Builds. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PortabilityDashboard.Snapshot onBuild(Path sourceRoot, PortabilityLinter.Target target, PortabilityDashboard.BuildStatus build, int testsPassed, int testsFailed)` | Verarbeitet einen Build: scannt den Quellbaum für das Ziel neu und ersetzt die Zeile dieses Ziels. | `sourceRoot`: Projekt- oder Plugin-Wurzel<br>`target`: Zielplattform<br>`build`: Status des Builds<br>`testsPassed`: bestandene Tests<br>`testsFailed`: fehlgeschlagene Tests | Zustand nach dem Build | `IOException`: wenn der Quellbaum nicht gelesen werden kann |
| `PortabilityDashboard.Snapshot snapshot()` | Liefert den aktuellen Zustand; Ziele ohne Build erscheinen mit Status `BuildStatus#NOT_BUILT`. | – | Zustand | – |
| `static List<String> render(PortabilityDashboard.Snapshot snapshot)` | Textdarstellung: je Ziel eine Kopfzeile, darunter je Befund eine Zeile mit `datei:zeile`. | `snapshot`: Zustand | Zeilen des Berichts | – |

## `PortabilityDashboard.BuildStatus`

```text
static final enum PortabilityDashboard.BuildStatus
```

Ergebnis des letzten Builds einer Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOT_BUILT` | Noch kein Build für dieses Ziel. |
| `PASSED` | Build erfolgreich. |
| `FAILED` | Build fehlgeschlagen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortabilityDashboard.BuildStatus[] values()` | – | – | – | – |
| `static PortabilityDashboard.BuildStatus valueOf(String name)` | – | `name` | – | – |

## `PortabilityDashboard.Issue`

```text
static final record PortabilityDashboard.Issue
```

Befund eines Ziels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `PortabilityDashboard.SourceLink` | Verweis auf die Quellzeile |
| `api` | `String` | verbotene oder nicht portable API |
| `reason` | `String` | Begründung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(PortabilityDashboard.SourceLink source, String api, String reason)` | – | `source`<br>`api`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortabilityDashboard.SourceLink source()` | – | – | – | – |
| `String api()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `PortabilityDashboard.Row`

```text
static final record PortabilityDashboard.Row
```

Zustand einer Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `PortabilityLinter.Target` | Zielplattform |
| `build` | `PortabilityDashboard.BuildStatus` | Status des letzten Builds |
| `testsPassed` | `int` | bestandene Tests des letzten Laufs |
| `testsFailed` | `int` | fehlgeschlagene Tests des letzten Laufs |
| `issues` | `List<PortabilityDashboard.Issue>` | offene Kompatibilitätsbefunde, nach Datei und Zeile sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(PortabilityLinter.Target target, PortabilityDashboard.BuildStatus build, int testsPassed, int testsFailed, List<PortabilityDashboard.Issue> issues)` | Erzeugt die Zeile und kopiert die Befundliste. | `target`: Zielplattform<br>`build`: Status des letzten Builds<br>`testsPassed`: bestandene Tests<br>`testsFailed`: fehlgeschlagene Tests<br>`issues`: Befunde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |
| `PortabilityDashboard.BuildStatus build()` | – | – | – | – |
| `int testsPassed()` | – | – | – | – |
| `int testsFailed()` | – | – | – | – |
| `List<PortabilityDashboard.Issue> issues()` | – | – | – | – |

## `PortabilityDashboard.Snapshot`

```text
static final record PortabilityDashboard.Snapshot
```

Gesamtzustand nach einem Build.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `buildCount` | `long` | Anzahl der verarbeiteten Builds |
| `rows` | `List<PortabilityDashboard.Row>` | eine Zeile je Zielplattform in Aufzählungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long buildCount, List<PortabilityDashboard.Row> rows)` | Erzeugt den Zustand und kopiert die Zeilen. | `buildCount`: Anzahl der verarbeiteten Builds<br>`rows`: Zeilen je Zielplattform | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long buildCount()` | – | – | – | – |
| `List<PortabilityDashboard.Row> rows()` | – | – | – | – |

## `PortabilityDashboard.SourceLink`

```text
static final record PortabilityDashboard.SourceLink
```

Verweis auf eine Quellzeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | absoluter Pfad der Datei |
| `line` | `int` | Zeile, 1-basiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceLink(String file, int line)` | – | `file`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | Darstellung im Format `datei:zeile`. | – | Verweis als Text | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `PortabilityLinter`

```text
final class PortabilityLinter
```

Portabilitäts-Linter (`#5508`) und verbotene-API-Gate (`#5509`). Scannt Java-Quelltext (Projektcode und Plugins) auf APIs, die auf einem Zielsystem nicht verfügbar sind: `java.awt`, `javax.imageio`, `java.io.File`, dynamisches Klassenladen und hartcodierte Windows-Pfadtrenner in String-Literalen. Kommentare und Literale werden vor dem Regelabgleich ausgeblendet, damit Treffer in Kommentaren nicht gemeldet werden; Pfadtrenner werden nur in Literalen geprüft. Der Scanner arbeitet rein textuell und ist daher eine Heuristik: vollständige Typprüfung findet der Compiler des jeweiligen Ziels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PortabilityLinter.Finding> scanSource(String fileName, String source, PortabilityLinter.Target target)` | Scannt einen einzelnen Quelltext für ein Ziel. | `fileName`: Anzeigename der Datei (für die Findings)<br>`source`: vollständiger Quelltext<br>`target`: Zielplattform | Verstöße in Zeilenreihenfolge, leer wenn portabel | – |
| `static List<PortabilityLinter.Finding> scanTree(Path root, PortabilityLinter.Target target)` | Scannt alle `.java`-Dateien unterhalb einer Wurzel für ein Ziel. Versteckte Verzeichnisse und `build`-Ordner werden übersprungen. | `root`: Projekt- oder Plugin-Wurzel<br>`target`: Zielplattform | alle Verstöße, sortiert nach Datei und Zeile | `IOException`: wenn die Wurzel nicht gelesen werden kann |
| `static void requireCompatible(Path root, PortabilityLinter.Target target)` | Bricht ab, sobald der Baum für das Ziel nicht portabel ist (`#5509`). | `root`: Projekt- oder Plugin-Wurzel<br>`target`: Zielplattform | – | `IOException`: wenn die Wurzel nicht gelesen werden kann<br>`IllegalStateException`: mit allen Fundstellen als Zeilen `datei:zeile api — Grund` |

## `PortabilityLinter.Finding`

```text
static final record PortabilityLinter.Finding
```

Ein einzelner Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Pfad relativ zur Wurzel, mit `/` als Trenner |
| `line` | `int` | 1-basierte Zeilennummer |
| `api` | `String` | Name der verbotenen API oder des Musters |
| `reason` | `String` | Begründung für Ziel-Inkompatibilität |
| `target` | `PortabilityLinter.Target` | betroffenes Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String file, int line, String api, String reason, PortabilityLinter.Target target)` | – | `file`<br>`line`<br>`api`<br>`reason`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String api()` | – | – | – | – |
| `String reason()` | – | – | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |

## `PortabilityLinter.Target`

```text
static final enum PortabilityLinter.Target
```

Zielplattform, für die ein Finding gilt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WEB` | Browser (WebAssembly / WebGL2). |
| `IOS` | iOS (AOT, kein Dynamic Class Loading). |
| `ANDROID` | Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortabilityLinter.Target[] values()` | – | – | – | – |
| `static PortabilityLinter.Target valueOf(String name)` | – | `name` | – | – |

## `PortCli`

```text
final class PortCli
```

Portierungs-Befehl `port` (`#5571`) ohne Studio-Oberfläche: Zielwahl, Linter und, mit `--run`, Installation und Start per ADB. Aufruf: `StudioCliRunner port <projectDir> --target android [--run] [--adb <pfad>]`. Der APK-Build ist nicht Teil dieses Befehls; das APK muss unter `[android] apk` in `kagayaki.toml` liegen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGETS` | `List<String>` | – | Ziele, die dieser Befehl bereitstellen kann. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(Path projectDir, String[] args, PrintStream out, PrintStream err)` | Führt den Befehl aus. | `projectDir`: Projektverzeichnis<br>`args`: Optionen nach dem Projektverzeichnis<br>`out`: Ausgabe<br>`err`: Fehlerausgabe | `0` bei Erfolg, `1` bei Lint- oder Geräte-Fehlern, `2` bei falscher Verwendung | `IOException`: wenn `kagayaki.toml` keine gültige `[android]`-Konfiguration hat |

## `PortingAssistant`

```text
final class PortingAssistant
```

Schrittmodell des Portierungsassistenten für eine neue Plattform (`#5569`). Die Schritte laufen in fester Reihenfolge: Zielwahl, Profil, Linterbefunde, Testbuild. Ein Schritt lässt sich nur abschließen, wenn er der nächste offene ist. Der Lint-Schritt gelingt nur ohne Fehler, der Testbuild nur bei erfolgreichem Lauf. Dieses Modell enthält keine Oberfläche und startet keinen Build; Studio-Dialog und Web-Build-Anbindung sind nicht umgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortingAssistant()` | Erzeugt einen Assistenten ohne abgeschlossene Schritte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<PortingAssistant.Step> nextStep()` | Liefert den nächsten offenen Schritt. | – | nächster Schritt; leer, wenn alle Schritte abgeschlossen sind | – |
| `void complete(PortingAssistant.Step step, String detail)` | Schließt den nächsten offenen Schritt ab. | `step`: Schritt, der erwartet wird<br>`detail`: Notiz | – | `IllegalStateException`: wenn `step` nicht der nächste offene Schritt ist |
| `void reviewLint(int errorCount)` | Prüft die Linterbefunde und schließt den Lint-Schritt nur bei null Fehlern ab. | `errorCount`: Anzahl der Linterfehler | – | `IllegalStateException`: bei offenen Fehlern oder falschem Schritt |
| `void reportTestBuild(boolean success)` | Meldet das Ergebnis des Testbuilds und schließt den Schritt nur bei Erfolg ab. | `success`: `true`, wenn der Testbuild gelungen ist | – | `IllegalStateException`: bei fehlgeschlagenem Build oder falschem Schritt |
| `List<PortingAssistant.Completed> completedSteps()` | Liefert die abgeschlossenen Schritte in Reihenfolge. | – | unveränderliche Kopie der Liste | – |

## `PortingAssistant.Completed`

```text
static final record PortingAssistant.Completed
```

Ein abgeschlossener Schritt mit Notiz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `step` | `PortingAssistant.Step` | abgeschlossener Schritt |
| `detail` | `String` | kurze Notiz, z. B. gewähltes Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Completed(PortingAssistant.Step step, String detail)` | Validiert den Eintrag. | `step`: Schritt<br>`detail`: Notiz | `NullPointerException`: bei `null`-Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortingAssistant.Step step()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `PortingAssistant.Step`

```text
static final enum PortingAssistant.Step
```

Schritte des Assistenten in ihrer festen Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TARGET` | Auswahl der Zielplattform. |
| `PROFILE` | Auswahl des Build-Profils. |
| `LINT_REVIEW` | Durchsicht der Linterbefunde. |
| `TEST_BUILD` | Testbuild der Zielplattform. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortingAssistant.Step[] values()` | – | – | – | – |
| `static PortingAssistant.Step valueOf(String name)` | – | `name` | – | – |

## `PortingEffortEstimator`

```text
final class PortingEffortEstimator
```

Portierungsaufwand-Schätzer (`#5599`). Prüft ein Projekt auf Java-APIs und Binärdateien, die auf einer Zielplattform nicht verfügbar sind, und zählt die blockierenden Befunde je Plattform. Der Aufwand ist eine Heuristik (`HOURS_PER_BLOCKER` je Befund), keine Messung. Java-Quelltext wird über `PortabilityLinter#scanTree` geprüft. Binärdateien im Projekt werden nach Dateiendung bewertet: native Bibliotheken (`.dll`, `.dylib`, `.exe`) blockieren alle Ziele, `.so` sowie Plugin-JARs (`.jar`) Web und iOS, weil dort kein dynamisches Laden möglich ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOURS_PER_BLOCKER` | `double` | `2.0` | Aufwand in Stunden je blockierendem Befund (Heuristik). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortingEffortEstimator.Report estimate(Path root)` | Schätzt den Portierungsaufwand eines Projektverzeichnisses. | `root`: Projektwurzel | Bericht mit einem Ergebnis je `PortabilityLinter.Target` | `IOException`: wenn das Projekt nicht gelesen werden kann |
| `static String render(PortingEffortEstimator.Report report)` | Textdarstellung des Berichts: je Plattform Status, Aufwand und die blockierenden Befunde. | `report`: Bericht aus `estimate(Path)` | mehrzeiliger Text | – |

## `PortingEffortEstimator.Blocker`

```text
static final record PortingEffortEstimator.Blocker
```

Blockierender Befund einer Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Fundstelle relativ zur Projektwurzel, mit `/` als Trenner; bei Java mit Zeilennummer |
| `api` | `String` | verbotene API oder Art der Binärdatei |
| `reason` | `String` | Begründung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blocker(String location, String api, String reason)` | – | `location`<br>`api`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String api()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `PortingEffortEstimator.PlatformEstimate`

```text
static final record PortingEffortEstimator.PlatformEstimate
```

Ergebnis für eine Zielplattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `PortabilityLinter.Target` | Zielplattform |
| `blockers` | `List<PortingEffortEstimator.Blocker>` | blockierende Befunde in stabiler Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformEstimate(PortabilityLinter.Target target, List<PortingEffortEstimator.Blocker> blockers)` | Kompakter Konstruktor: kopiert die Befundliste unveränderlich. | `target`<br>`blockers` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocked()` | Ob mindestens ein Befund das Ziel blockiert. | – | `true`, wenn blockierende Befunde vorliegen | – |
| `double effortHours()` | Geschätzter Aufwand in Stunden. | – | Befundanzahl mal `PortingEffortEstimator#HOURS_PER_BLOCKER` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortabilityLinter.Target target()` | – | – | – | – |
| `List<PortingEffortEstimator.Blocker> blockers()` | – | – | – | – |

## `PortingEffortEstimator.Report`

```text
static final record PortingEffortEstimator.Report
```

Gesamtbericht über alle Zielplattformen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platforms` | `List<PortingEffortEstimator.PlatformEstimate>` | je Zielplattform ein Ergebnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<PortingEffortEstimator.PlatformEstimate> platforms)` | Kompakter Konstruktor: kopiert die Plattformliste unveränderlich. | `platforms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PortingEffortEstimator.PlatformEstimate> platforms()` | – | – | – | – |

## `PostFxNodeEditor`

```text
final class PostFxNodeEditor extends UiNode
```

Knoteneditor für den `PostFxComposer` (`#1552`): Ausgang eines Knotens per Ziehen auf einen Eingang verbinden. Verbindungen, die einen Zyklus schlössen, werden abgelehnt; jeder Stand wird mit dem RenderGraph des Composers geprüft, und nur ein gültiger Graph lässt sich als `.vjava`-Preset speichern. Noch nicht in das `StudioWindowController`-Layout eingehängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NODE_WIDTH` | `float` | `140.0` | Breite eines Knotens. |
| `NODE_HEIGHT` | `float` | `56.0` | Höhe eines Knotens. |
| `PORT` | `float` | `14.0` | Kantenlänge eines Anschlusses. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxNodeEditor()` | Erzeugt den Editor mit Quelle und Ausgabe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String addNode(PostFxNodeEditor.Kind kind, float x, float y)` | Legt einen Knoten an. | `kind`: Art<br>`x`: Position im Editor<br>`y`: Position im Editor | ID (`scene`, `backbuffer` oder Art mit laufender Nummer) | – |
| `boolean connect(String from, String to, int port)` | Verbindet den Ausgang eines Knotens mit einem Eingang; eine vorhandene Verbindung wird ersetzt. | `from`: Quelle<br>`to`: Ziel<br>`port`: Eingangsnummer | `false`, wenn abgelehnt (Zyklus oder unmöglicher Anschluss); der Graph bleibt dann unverändert | – |
| `String inputOf(String id, int port)` | Liefert die Quelle eines Eingangs. | `id`: Knoten<br>`port`: Eingang | Quell-ID oder `null` | – |
| `String message()` | Liefert die letzte Meldung. | – | Meldung oder leer | – |
| `List<String> validate()` | Prüft den Graphen. | – | Probleme; leer = gültig | – |
| `String toVJava()` | Erzeugt das Preset: je Zeile der Composer-Deklaration ein `define`. | – | `.vjava`-Quelltext | `IllegalStateException`: bei ungültigem Graphen |
| `boolean save(Path file)` | Speichert einen gültigen Graphen. | `file`: Zieldatei | `false` bei ungültigem Graphen (Meldung in `message()`, nichts geschrieben) | `IOException`: bei Schreibfehlern |
| `Rect2f outputPort(String id)` | Fläche eines Ausgangsanschlusses. | `id`: Knoten | Rechteck | – |
| `Rect2f inputPort(String id, int port)` | Fläche eines Eingangsanschlusses. | `id`: Knoten<br>`port`: Eingang | Rechteck | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `PostFxNodeEditor.Kind`

```text
static final enum PostFxNodeEditor.Kind
```

Knotenarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Szenenbild (genau einmal). |
| `BLUR` | Weichzeichner. |
| `BLOOM` | Bloom. |
| `LUT` | Farbtabelle. |
| `BLEND` | Mischen zweier Bilder. |
| `OUTPUT` | Bildschirm (genau einmal). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxNodeEditor.Kind[] values()` | – | – | – | – |
| `static PostFxNodeEditor.Kind valueOf(String name)` | – | `name` | – | – |
| `int inputs()` | Anzahl der Eingänge. | – | Eingänge | – |

## `PrefabStampTool`

```text
final class PrefabStampTool
```

Prefab-Stamp-Werkzeug des Level-Editors (`#3846`): setzt ganze Entity-Prefabs auf Terrain oder Meshes, richtet sie an der Oberflächennormale aus und wendet optional eine Zufallsdrehung um die Normale sowie Skalierungs-Jitter an. Die Normale wird aus der Oberfläche am Stempelpunkt und an acht Punkten auf dem Wurzelring des Prefabs gemittelt (robust gegen kleine Unebenheiten). Anschließend wird das Prefab senkrecht so verschoben, dass sein höchster Wurzelpunkt die Oberfläche genau berührt: nichts schwebt, die übrigen Wurzelpunkte sind höchstens eingegraben. Die Ergebnisse (`Placement`) tragen die volle Ausrichtung und Skalierung; das `WorldEditorScene.EditorEntity` der Szene speichert bisher nur Position und Gier und nimmt sie noch nicht auf. Nicht thread-sicher (Zufallsfolge).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabStampTool(PrefabStampTool.Settings settings)` | Erzeugt das Werkzeug. | `settings`: Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<PrefabStampTool.Placement> stamp(PrefabStampTool.Prefab prefab, PrefabStampTool.Surface surface, double x, double z)` | Stempelt ein Prefab an einen Punkt der Oberfläche. | `prefab`: Prefab<br>`surface`: Oberfläche<br>`x`: Welt X<br>`z`: Welt Z | Platzierung oder leer, wenn dort keine Oberfläche liegt | – |
| `static Vec3 ringPoint(double radius, int index, int count, double phase)` | Punkt auf dem Wurzelring in lokalen Koordinaten (XZ-Ebene). | `radius`: Ringradius<br>`index`: Punktindex<br>`count`: Punktzahl<br>`phase`: Startwinkel in Radiant | lokaler Punkt mit `y = 0` | – |
| `static PrefabStampTool.Surface terrain(TerrainSculptor terrain, double originX, double originY, double originZ)` | Terrain-Oberfläche über einer `TerrainSculptor`-Höhenkarte; Dreiecke wie im Physik-Collider und im CDLOD-Gitter (Diagonale von `(x, z)` nach `(x+1, z+1)`). | `terrain`: Höhenkarte<br>`originX`: Weltposition des Texels `(0, 0)` in X<br>`originY`: vertikaler Versatz<br>`originZ`: Weltposition des Texels `(0, 0)` in Z | Oberfläche | – |
| `static PrefabStampTool.Surface mesh(float[] vertices, int[] triangles)` | Mesh-Oberfläche: die nach oben zeigenden Dreiecke eines Dreiecksnetzes; getroffen wird das höchste Dreieck über dem Punkt (Brute Force, gedacht für Editor-Stempel einzelner Objekte). | `vertices`: Eckpunkte `x, y, z` hintereinander<br>`triangles`: Indexdreiecke (je drei Indizes, so geordnet, dass `(b − a) × (c − a)` nach +Y zeigt) | Oberfläche | `IllegalArgumentException`: bei ungültigen Feldlängen |

## `PrefabStampTool.Hit`

```text
static final record PrefabStampTool.Hit
```

Oberflächentreffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vec3` | Punkt auf der Oberfläche |
| `normal` | `Vec3` | Einheitsnormale (zeigt nach oben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(Vec3 point, Vec3 normal)` | – | `point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 point()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |

## `PrefabStampTool.Part`

```text
static final record PrefabStampTool.Part
```

Teil eines Prefabs (eine Entity des Entity-Baums).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Entity-Name |
| `offset` | `Vec3` | Position relativ zum Prefab-Ursprung (Wurzelpunkt am Boden, Y nach oben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Part(String name, Vec3 offset)` | Prüft die Angaben. | `name`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Vec3 offset()` | – | – | – | – |

## `PrefabStampTool.PlacedPart`

```text
static final record PrefabStampTool.PlacedPart
```

Platzierte Entity eines Prefabs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Entity-Name |
| `position` | `Vec3` | Weltposition |
| `rotation` | `Quat` | Weltdrehung |
| `scale` | `double` | Maßstab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlacedPart(String name, Vec3 position, Quat rotation, double scale)` | – | `name`<br>`position`<br>`rotation`<br>`scale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double scale()` | – | – | – | – |

## `PrefabStampTool.Placement`

```text
static final record PrefabStampTool.Placement
```

Ergebnis eines Stempels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `prefab` | `String` | Prefab-Name |
| `position` | `Vec3` | Weltposition des Prefab-Ursprungs (Wurzelpunkt) |
| `rotation` | `Quat` | Weltdrehung des Prefabs |
| `scale` | `double` | Maßstab |
| `parts` | `List<PrefabStampTool.PlacedPart>` | platzierte Entities |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(String prefab, Vec3 position, Quat rotation, double scale, List<PrefabStampTool.PlacedPart> parts)` | – | `prefab`<br>`position`<br>`rotation`<br>`scale`<br>`parts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 toWorld(Vec3 local)` | Weltposition eines Punktes im lokalen Prefab-Raum. | `local`: Punkt relativ zum Prefab-Ursprung (ungeskaliert) | Weltpunkt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String prefab()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double scale()` | – | – | – | – |
| `List<PrefabStampTool.PlacedPart> parts()` | – | – | – | – |

## `PrefabStampTool.Prefab`

```text
static final record PrefabStampTool.Prefab
```

Prefab: Entity-Baum mit Wurzelring.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Prefab-Name |
| `rootRadius` | `double` | Radius des Wurzelrings (Stammfuß) in Metern; liegt in der lokalen XZ-Ebene |
| `parts` | `List<PrefabStampTool.Part>` | Entities des Prefabs (mindestens eine) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Prefab(String name, double rootRadius, List<PrefabStampTool.Part> parts)` | Prüft Radius und Teileliste. | `name`<br>`rootRadius`<br>`parts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double rootRadius()` | – | – | – | – |
| `List<PrefabStampTool.Part> parts()` | – | – | – | – |

## `PrefabStampTool.Settings`

```text
static final record PrefabStampTool.Settings
```

Stempel-Einstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `alignToNormal` | `boolean` | `true` = Hochachse folgt der Oberflächennormale, sonst bleibt das Prefab senkrecht |
| `randomYaw` | `boolean` | `true` = zufällige Drehung um die Hochachse des Prefabs |
| `scaleJitter` | `double` | Streuung des Maßstabs `0..0.9`: Faktor gleichverteilt in `[1−j, 1+j]` |
| `seed` | `long` | Startwert der Zufallsfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(boolean alignToNormal, boolean randomYaw, double scaleJitter, long seed)` | Prüft die Streuung. | `alignToNormal`<br>`randomYaw`<br>`scaleJitter`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean alignToNormal()` | – | – | – | – |
| `boolean randomYaw()` | – | – | – | – |
| `double scaleJitter()` | – | – | – | – |
| `long seed()` | – | – | – | – |

## `PrefabStampTool.Surface`

```text
static interface PrefabStampTool.Surface
```

Oberfläche, auf die gestempelt wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PrefabStampTool.Hit hitDown(double x, double z)` | Oberflächenpunkt senkrecht unter `(x, z)`: die höchste nach oben zeigende Fläche. | `x`: Welt X<br>`z`: Welt Z | Treffer oder `null`, wenn dort keine Oberfläche liegt | – |

## `ProfilerTraceExporter`

```text
final class ProfilerTraceExporter
```

Exportiert Profiler-Spannen (CPU, GPU, Script, Audio) als Chrome-Trace-Event-JSON für `chrome://tracing` oder Perfetto (`#1398`). Jede Span wird als vollständiges Ereignis mit Phase `X` geschrieben; `ts` und `dur` stehen in Mikrosekunden. `Recorder#toJson()` lehnt ungeschlossene Spannen ab. Die Prüfung umfasst die verwendeten Felder und Zeitstempel; sie ist kein Abgleich gegen ein externes JSON-Schema.

## `ProfilerTraceExporter.Category`

```text
static final enum ProfilerTraceExporter.Category
```

Kategorie einer Profiler-Span.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Prozessor-Zeit der Simulation und Ausgabe. |
| `GPU` | Grafikkarten-Zeit. |
| `SCRIPT` | Skript-Laufzeit (vJava). |
| `AUDIO` | Audio-Verarbeitung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProfilerTraceExporter.Category[] values()` | – | – | – | – |
| `static ProfilerTraceExporter.Category valueOf(String name)` | – | `name` | – | – |

## `ProfilerTraceExporter.Recorder`

```text
static final class ProfilerTraceExporter.Recorder
```

Sammelt Spannen eines Threads. `begin(String, Category, long)` und `end(long)` bilden die Verschachtelung über einen Stapel: die zuletzt geöffnete Span wird zuerst geschlossen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Recorder()` | Erzeugt einen leeren Recorder ohne offene Spannen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(String name, ProfilerTraceExporter.Category category, long startNanos)` | Öffnet eine Span. | `name`: Name der Span<br>`category`: Kategorie der Span<br>`startNanos`: Startzeit in Nanosekunden, nicht negativ | – | `IllegalArgumentException`: bei ungültigen Feldern |
| `void end(long endNanos)` | Schließt die zuletzt geöffnete Span. | `endNanos`: Endzeit in Nanosekunden, nicht vor dem Start | – | `IllegalStateException`: wenn keine Span offen ist<br>`IllegalArgumentException`: wenn die Endzeit vor dem Start liegt |
| `List<ProfilerTraceExporter.Span> spans()` | Liefert die abgeschlossenen Spannen in Abschlussreihenfolge. | – | unveränderliche Kopie der Spannen | – |
| `String toJson()` | Exportiert alle abgeschlossenen Spannen als Chrome-Trace-JSON. | – | JSON-Text mit dem Feld `traceEvents` | `IllegalStateException`: wenn noch Spannen offen sind |

## `ProfilerTraceExporter.Span`

```text
static final record ProfilerTraceExporter.Span
```

Abgeschlossene Profiler-Span.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Span, nicht leer |
| `category` | `ProfilerTraceExporter.Category` | Kategorie der Span |
| `startNanos` | `long` | Startzeit in Nanosekunden, nicht negativ |
| `durationNanos` | `long` | Dauer in Nanosekunden, nicht negativ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(String name, ProfilerTraceExporter.Category category, long startNanos, long durationNanos)` | Prüft die Felder der Span. | `name`<br>`category`<br>`startNanos`<br>`durationNanos` | `IllegalArgumentException`: bei leerem Namen, fehlender Kategorie oder negativen Zeiten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ProfilerTraceExporter.Category category()` | – | – | – | – |
| `long startNanos()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |

## `ProjectRefactorService`

```text
final class ProjectRefactorService
```

Project refactoring, scaffolding, backup, version-bumping, external asset import, and batch script formatting service for KAGAYAKI Studio (`#0131`, `#0132`, `#0148`, `#0149`, `#0155`, `#0166`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectRefactorService()` | Creates a new `ProjectRefactorService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ProjectRefactorService.RenameResult renameLabel(Path projectRoot, String oldLabel, String newLabel)` | Renames a script label across `label`, `jump`, `call`, `menu`, `on_collide`, `on_overlap`, `on_interact`, `trigger_zone`, `after`, `spawn_cutscene`, screen actions, and `project.vjava.json` (`#0132`). | `projectRoot`: project root directory<br>`oldLabel`: existing label name<br>`newLabel`: replacement label name | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `ProjectRefactorService.RenameResult renameAssetTag(Path projectRoot, String oldTag, String newTag)` | Renames an image/sprite tag consistently across `image`, `show`, `hide`, `move`, `rotate`, `scale`, `wasd_init`, and `physics_init` statements (`#0132`). | `projectRoot`: project root directory<br>`oldTag`: existing sprite/image tag<br>`newTag`: replacement sprite/image tag | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `int duplicateProject(Path sourceDir, Path targetDir)` | Safely duplicates a project directory excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`targetDir`: destination backup directory | number of files copied | `IOException`: if copying fails |
| `Path archiveProjectZip(Path sourceDir, Path outputZip)` | Archives a project directory to a ZIP backup excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`outputZip`: destination ZIP archive path | normalized path to written ZIP archive | `IOException`: if archiving fails |
| `Path createNewScript(Path projectRoot, String relativeScriptPath, String initialLabel)` | Creates a new `.vjava` script file inside `projectRoot` with an initial starter label and return stub so `ProjectScanner#scan(Path)` indexes it immediately (`#0155`). | `projectRoot`: project root directory<br>`relativeScriptPath`: relative script path (e.g., `"scenes/chap2.vjava"`)<br>`initialLabel`: initial label identifier | normalized path to the newly created script file | `IOException`: if file already exists or writing fails |
| `String bumpProjectVersion(Path projectRoot, ProjectRefactorService.VersionBump bump)` | Increments the semantic version stored in `project.vjava.json` and saves it (`#0166`). | `projectRoot`: project root directory<br>`bump`: semantic version bump component | updated semantic version string | `IOException`: if loading or saving `project.vjava.json` fails |
| `Path importExternalAsset(Path projectRoot, Path externalFile)` | Imports an external PNG/JPG/WEBP/WAV/OGG file into the project's organized `assets/` subdirectory (`assets/images/` or `assets/audio/`) (`#0148`). | `projectRoot`: project root directory<br>`externalFile`: source media file | normalized path inside project `assets/` | `IOException`: if copying fails |
| `List<ProjectRefactorService.FormatFileResult> formatAllScripts(Path projectRoot, boolean dryRun)` | Batch-formats all `.vjava` scripts in `projectRoot` using `VJavaScriptFormatter` and verifies structural AST equivalence per file (`#0149`). | `projectRoot`: project root directory<br>`dryRun`: when `true`, returns diffs without overwriting files | immutable list of `FormatFileResult` entries | `IOException`: if reading or writing script files fails |

## `ProjectRefactorService.FormatFileResult`

```text
static final record ProjectRefactorService.FormatFileResult
```

Preview / result of batch formatting a single script file (`#0149`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized script file path |
| `changed` | `boolean` | `true` when formatted text differs from original |
| `astPreserved` | `boolean` | `true` when parsed label/statement counts match pre-format AST |
| `formattedText` | `String` | formatted script content |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatFileResult(Path file, boolean changed, boolean astPreserved, String formattedText)` | – | `file`<br>`changed`<br>`astPreserved`<br>`formattedText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `boolean changed()` | – | – | – | – |
| `boolean astPreserved()` | – | – | – | – |
| `String formattedText()` | – | – | – | – |

## `ProjectRefactorService.RenameResult`

```text
static final record ProjectRefactorService.RenameResult
```

Summary of a batch rename refactoring across project scripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filesModified` | `int` | number of `.vjava` files updated |
| `replacements` | `int` | total token occurrences rewritten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameResult(int filesModified, int replacements)` | – | `filesModified`<br>`replacements` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int filesModified()` | – | – | – | – |
| `int replacements()` | – | – | – | – |

## `ProjectRefactorService.VersionBump`

```text
static final enum ProjectRefactorService.VersionBump
```

Semantic version bump component (`#0166`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATCH` | Increments the patch component (`x.y.Z -> x.y.(Z+1)`). |
| `MINOR` | Increments the minor component and resets patch (`x.Y.z -> x.(Y+1).0`). |
| `MAJOR` | Increments the major component and resets minor/patch (`X.y.z -> (X+1).0.0`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectRefactorService.VersionBump[] values()` | – | – | – | – |
| `static ProjectRefactorService.VersionBump valueOf(String name)` | – | `name` | – | – |

## `ProjectSearchService`

```text
final class ProjectSearchService
```

Deterministic full-text and regex search service across KAGAYAKI project files. Skips build, VCS, and runtime directories (`.git`, `build`, `.gradle`, `saves`, `out`, `dist`) as well as binary files, returning results sorted deterministically by project-relative path, 1-based line number, and 1-based column.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIPPED_DIRECTORIES` | `Set<String>` | – | Directory names excluded from recursive project searches. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectSearchService()` | Creates a new `ProjectSearchService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ProjectSearchService.SearchMatch> searchPlainText(Path projectRoot, String query, boolean caseSensitive)` | Searches all text files under `projectRoot` for plain-text occurrences of `query`. | `projectRoot`: root directory of the project (must not be `null`)<br>`query`: non-empty literal search string (must not be `null`)<br>`caseSensitive`: `true` for case-sensitive matching, `false` for case-insensitive matching | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `query` is empty or `projectRoot` is not a directory<br>`UncheckedIOException`: if filesystem traversal fails |
| `List<ProjectSearchService.SearchMatch> searchRegex(Path projectRoot, Pattern pattern)` | Searches all text files under `projectRoot` using the compiled regex `pattern`. | `projectRoot`: root directory of the project (must not be `null`)<br>`pattern`: compiled regular expression pattern (must not be `null` or empty) | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `pattern` has an empty expression or `projectRoot` is invalid<br>`UncheckedIOException`: if filesystem traversal fails |
| `ProjectSearchService.ReplaceResult replacePlainText(Path projectRoot, String query, String replacement, boolean caseSensitive, boolean dryRun)` | Replaces all plain-text occurrences of `query` with `replacement` across text files under `projectRoot` (`dryRun=true` returns previews without writing files). | `projectRoot`: project root directory<br>`query`: non-empty literal search string<br>`replacement`: replacement string<br>`caseSensitive`: whether matching is case-sensitive<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |
| `ProjectSearchService.ReplaceResult replaceRegex(Path projectRoot, Pattern pattern, String replacement, boolean dryRun)` | Replaces all regex matches of `pattern` with `replacement` across text files under `projectRoot`. | `projectRoot`: project root directory<br>`pattern`: compiled regex pattern<br>`replacement`: regex replacement string<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |

## `ProjectSearchService.FileReplacePreview`

```text
static final record ProjectSearchService.FileReplacePreview
```

Preview of replacements applied to a single file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized file path |
| `replacements` | `int` | number of matches replaced inside this file |
| `updatedPreview` | `String` | resulting file content preview |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileReplacePreview(Path file, int replacements, String updatedPreview)` | – | `file`<br>`replacements`<br>`updatedPreview` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int replacements()` | – | – | – | – |
| `String updatedPreview()` | – | – | – | – |

## `ProjectSearchService.ReplaceResult`

```text
static final record ProjectSearchService.ReplaceResult
```

Summary result of a project-wide search-and-replace or dry-run preview operation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalReplacements` | `int` | total occurrences replaced across all matched files |
| `modifiedFiles` | `int` | number of files modified |
| `previews` | `List<ProjectSearchService.FileReplacePreview>` | immutable per-file replacement previews |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplaceResult(int totalReplacements, int modifiedFiles, List<ProjectSearchService.FileReplacePreview> previews)` | Normalizes preview list. | `totalReplacements`<br>`modifiedFiles`<br>`previews` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalReplacements()` | – | – | – | – |
| `int modifiedFiles()` | – | – | – | – |
| `List<ProjectSearchService.FileReplacePreview> previews()` | – | – | – | – |

## `ProjectSearchService.SearchMatch`

```text
static final record ProjectSearchService.SearchMatch
```

Single text search match within a project file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized absolute path to the matched file |
| `lineNumber` | `int` | 1-based line number within `file` |
| `column` | `int` | 1-based column offset where the match begins |
| `lineText` | `String` | full line content without line terminators |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SearchMatch(Path file, int lineNumber, int column, String lineText)` | Validates match coordinates and normalizes `lineText`. | `file`<br>`lineNumber`<br>`column`<br>`lineText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String lineText()` | – | – | – | – |

## `ProjectTemplateGenerator`

```text
final class ProjectTemplateGenerator
```

Generates complete, lint-clean KAGAYAKI starter projects with `project.vjava.json`, `.vjava` scripts (including embedded Java classes, `layeredimage` with lip-sync mouth groups, branching choices, UI screen, and English translation), plus procedural PNG and WAV assets generated without `java.awt.*` or `javax.imageio.*`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path generate(Path targetDir)` | Generates a starter KAGAYAKI project in `targetDir` using a default title, `"2D"` render mode, and `TemplateType#STARTER`. | `targetDir`: destination project root directory | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode)` | Generates a starter KAGAYAKI project in `targetDir` with the specified title and render mode, defaulting to `TemplateType#STARTER`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` with custom author metadata using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType, String starterLanguage)` | Generates a KAGAYAKI project in `targetDir` with custom author and starter language (`"deutsch"` or `"english"`) (`#0909`). | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset<br>`starterLanguage`: base script language (`"deutsch"` or `"english"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |

## `ProjectTemplateGenerator.TemplateType`

```text
static final enum ProjectTemplateGenerator.TemplateType
```

Available project scaffolding templates offered in Studio and CLI generators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_DEMO` | Full playable demo template with Main Menu, Save/Load screens, branching story, and WASD arena. |
| `STARTER` | Classic compact visual-novel starter template (3 labels, layeredimage, HUD, EN translation). |
| `MINIMAL` | Lightweight minimal project skeleton with entry label and HUD badge. |
| `ACTION_ADVENTURE_2D` | Walkable 2D action-adventure template with platforms, NPCs, dialog zones, and key puzzle. |
| `HYBRID_3D_EXPLORATION` | Hybrid 3D exploration template with 3D hall/pillar meshes, WASD3D camera, fog, and 2D backdrop fallback. |
| `HYBRID_3D_MYSTERY` | Hybrid 3D mystery interrogation template combining 3D scene clues with ADV questioning (#0867). |
| `NVL_LITERARY` | Literary NVL narrative preset with full-screen prose, epigraphs, and glossary cards (#0868). |
| `TUTORIAL_5_MIN` | Five-minute interactive walkthrough covering say, menu, show, move, WASD, collide &amp; Java (#0869). |
| `SANDBOX_2D_LAB` | Open 2D WASD + physics playground laboratory for rapid DSL prototyping (#0900). |
| `TOP_DOWN_RPG` | Walkable top-down RPG: layered tilemap, village NPCs, quest log, inventory, dungeon portal (#3028). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectTemplateGenerator.TemplateType[] values()` | – | – | – | – |
| `static ProjectTemplateGenerator.TemplateType valueOf(String name)` | – | `name` | – | – |

## `ProjectTemplateWizard`

```text
final class ProjectTemplateWizard
```

Neues-Projekt-Assistent mit Vorlagen für Kinetic-Novel und Hybrid-Spiel (`#5379`). Der Assistent erzeugt die Projekte über `OfficialTemplateCatalog`; der Editor-Dialog in IntelliJ und VSCode fehlt noch. Dating-Sim hat im `ProjectTemplateGenerator` keine Vorlage und steht deshalb in `UNAVAILABLE`. Kinetic-Novel wird auf die Starter-Visual-Novel abgebildet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PRESETS` | `List<ProjectTemplateWizard.Preset>` | – | Vorlagen, die der Assistent anbietet. |
| `UNAVAILABLE` | `List<String>` | – | Vorlagen aus der Vorgabe ohne Generator-Unterstützung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path create(ProjectTemplateWizard.Preset preset, Path targetDir)` | Legt ein Projekt aus einer Vorlage an. | `preset`: gewählte Vorlage<br>`targetDir`: Zielverzeichnis | Projekt-Wurzel | `IOException`: wenn Dateien nicht geschrieben werden können |

## `ProjectTemplateWizard.Preset`

```text
static final record ProjectTemplateWizard.Preset
```

Auswählbare Vorlage im Assistenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Anzeigename |
| `template` | `ProjectTemplateGenerator.TemplateType` | Generator-Vorlage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preset(String label, ProjectTemplateGenerator.TemplateType template)` | Prüft, dass Anzeigename und Vorlage gesetzt sind. | `label`: Anzeigename<br>`template`: Vorlage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `ProjectTemplateGenerator.TemplateType template()` | – | – | – | – |

## `PseudoLocEngine`

```text
final class PseudoLocEngine
```

Multi-Profil-Pseudolokalisierung (`#2643`). Erzeugt aus einem Quelltext vier gezielte Test-Locales: • `de-PSEUDO`: reine ASCII-Buchstaben, Länge +35 % (Expansions-Simulation), • `acc-PSEUDO`: Diakritika auf jedem Buchstaben, Länge +20 % (Diakritika-Stress), • `ja-PSEUDO`: ASCII-Zeichen als CJK-Vollbreite (U+FF01–U+FF5E), Länge +30 %, • `ar-PSEUDO`: RTL-Simulation mit Bidi-Umschluss (RLE/PDF) und isoliertem Platzhalter (`LRI/PDI`), Länge +30 %. Platzhalter `{tags}` und `[vars]` bleiben zeichengenau und in unveränderter Reihenfolge erhalten. Die Längenerhöhung ist deterministisch: Für `v` sichtbare Codepunkte (ohne Platzhalter und Präfix) werden `ceil(v * (Prozent - 100) / 100)` Füllzeichen angehängt. Jeder Ausgabe ist ein eindeutiger Segment-Präfix `<Kürzel>:<Segment-ID>` vorangestellt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocEngine()` | Erstellt eine `PseudoLocEngine`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String transform(String sourceText, PseudoLocEngine.Profile profile, String segmentId)` | Erzeugt die pseudolokalisierte Fassung eines Quelltexts für ein Profil. | `sourceText`: Quelltext mit optionalen `{tags}` und `[vars]`<br>`profile`: Ziel-Profil<br>`segmentId`: eindeutige Segment-ID (nur `A-Z a-z 0-9 _ . -`, max. 64 Zeichen) | pseudolokalisierter Text mit Segment-Präfix | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Segment-ID ungültig ist |
| `static int visibleCodePointCount(String sourceText)` | Zählt die sichtbaren Codepunkte eines Quelltexts ohne `{tags}` und `[vars]`. | `sourceText`: Quelltext | Anzahl sichtbarer Codepunkte | `NullPointerException`: wenn `sourceText` `null` ist |
| `static int expectedPadCodePoints(int visibleCodePoints, PseudoLocEngine.Profile profile)` | Berechnet die Anzahl der Füllzeichen für eine Quelllänge und ein Profil (aufgerundet, ganzzahlig). | `visibleCodePoints`: sichtbare Codepunkte des Quelltexts<br>`profile`: Ziel-Profil | Anzahl anzuhängender Füllzeichen | `NullPointerException`: wenn `profile` `null` ist |

## `PseudoLocEngine.Profile`

```text
static final enum PseudoLocEngine.Profile
```

Pseudolokalisierungs-Profil mit Locale-Kennung, Präfix-Kürzel, Längenfaktor in Prozent und Füllzeichen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DE_EXPANSION` | Expansions-Simulation: `de-PSEUDO`, +35 %. |
| `ACCENTED` | Diakritika-Stress: `acc-PSEUDO`, +20 %. |
| `CJK_FULLWIDTH` | CJK-Vollbreite: `ja-PSEUDO`, +30 %. |
| `RTL_MIRROR` | RTL-Simulation: `ar-PSEUDO`, +30 %. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PseudoLocEngine.Profile[] values()` | – | – | – | – |
| `static PseudoLocEngine.Profile valueOf(String name)` | – | `name` | – | – |
| `String localeTag()` | Liefert die Locale-Kennung des Profils. | – | z. B. `de-PSEUDO` | – |
| `String prefixCode()` | Liefert das kurze Präfix-Kürzel des Profils. | – | z. B. `DE` | – |
| `int expansionPercent()` | Liefert den Längenfaktor in Prozent (135 entspricht +35 %). | – | Längenfaktor in Prozent | – |
| `char padChar()` | Liefert das Füllzeichen, mit dem die Längenerhöhung aufgefüllt wird. | – | Füllzeichen | – |

## `PseudoLocLayoutAuditor`

```text
final class PseudoLocLayoutAuditor
```

Headless-Clipping- und Overlap-Detektor für Pseudolokalisierung (`#2644`). Prüft einen bereits gelayouteten `UiNode`-Baum auf Text, der seinen Container überläuft (`CODE_TEXT_OVERFLOW`), und auf Geschwister-Textfelder, deren Begrenzungsrechtecke sich überlappen (`CODE_TEXT_OVERLAP`). Die Textmaße berechnet `StyledTextLayout` mit einem `FontManager`, also ohne GL-Kontext. Der Aufrufer legt die Texte in der Pseudo-Locale an (z. B. über `PseudoLocEngine`) und ruft vorher `root.layout(...)` auf. Ein Befund trägt den exakten Widget-Pfad: Segmente aus der `id` des Knotens, sonst aus Klassenname und Index unter dem Elternteil, getrennt durch `/`. `run(UiNode, PrintStream)` gibt den Bericht aus und liefert den CI-Exit-Code `1` bei mindestens einem Befund, sonst `0`. Nicht abgedeckt: das automatische Rendern aller registrierten Screens (braucht den GL-Kontext des Studios). Geprüft werden die Layout-Bounds eines übergebenen Baums.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_TEXT_OVERFLOW` | `String` | `"TEXT_OVERFLOW"` | Diagnosecode: Text läuft über die Innenfläche seines Knotens hinaus. |
| `CODE_TEXT_OVERLAP` | `String` | `"TEXT_OVERLAP"` | Diagnosecode: zwei Textknoten derselben Eltern überlappen sich. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocLayoutAuditor()` | Erstellt einen `PseudoLocLayoutAuditor`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PseudoLocLayoutAuditor.Finding> audit(UiNode root)` | Prüft den Baum und liefert alle Befunde in Traversierungsreihenfolge. | `root`: Wurzelknoten, dessen Layout bereits berechnet ist | Befunde; leer, wenn kein Text überläuft oder überlappt | `NullPointerException`: wenn `root` `null` ist |
| `static int run(UiNode root, PrintStream out)` | Gibt den Bericht aus und liefert den CI-Exit-Code. | `root`: Wurzelknoten mit berechnetem Layout<br>`out`: Ausgabe für den Bericht | `1` bei mindestens einem Befund, sonst `0` | `NullPointerException`: wenn ein Argument `null` ist |

## `PseudoLocLayoutAuditor.Finding`

```text
static final record PseudoLocLayoutAuditor.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | exakter Widget-Pfad des betroffenen Knotens |
| `code` | `String` | Diagnosecode |
| `message` | `String` | Beschreibung mit Maßen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String path, String code, String message)` | Prüft die Felder. | `path`: Widget-Pfad<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices`

```text
final class QualityAssuranceAndReleaseServices
```

Chapter 12 quality assurance, roadmap statistics, repository link validation, compatibility notice formatting, live sprite inspection, studio collision warper, screenshot export formatters, changelog validation, and consolidated multi-template playtest runner (`#0982`, `#0986`, `#0989`, `#1005`, `#1006`, `#1010`, `#1011`, `#1016`, `#1017`).

## `QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper`

```text
static final class QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper
```

Studio-only instant scenario warper moving the player sprite directly to a target object to test `on_collide` outcomes rapidly (`#1006`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArenaScenarioCollisionWarper()` | Creates an `ArenaScenarioCollisionWarper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean warpPlayerToTarget(SceneController controller, String playerTag, String targetTag, boolean studioMode)` | Warps `playerTag` onto `targetTag`'s coordinates when running inside Studio mode (`#1006`). | `controller`: target stage controller<br>`playerTag`: player sprite tag<br>`targetTag`: goal/hazard sprite tag<br>`studioMode`: must be `true`; standalone runtime strictly blocks warping | `true` if both sprites exist in Studio mode and player was warped | – |

## `QualityAssuranceAndReleaseServices.ChangelogReleaseValidator`

```text
static final class QualityAssuranceAndReleaseServices.ChangelogReleaseValidator
```

Validates that `docs/CHANGELOG_DEV.md` contains properly formatted versioned entries before cutting releases (`#1016`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChangelogReleaseValidator()` | Creates a `ChangelogReleaseValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean validate(Path changelogPath)` | Checks that `changelogPath` exists and defines at least one structured version heading (`#1016`). | `changelogPath`: path to `docs/CHANGELOG_DEV.md` | `true` if valid structured changelog entries are present | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel`

```text
static final class QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel
```

Real-time Studio sprite inspector snapshot table capturing every stage sprite's live position, resolved hitbox, and active WASD control status (`#1005`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveSpriteInspectorModel()` | Creates a `LiveSpriteInspectorModel`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow> captureRows(SceneController controller)` | Captures immutable live sprite rows from `controller` (`#1005`). | `controller`: stage controller from Window B (must not be `null`) | immutable list of `SpriteRow` | – |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow`

```text
static final record QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow
```

Immutable row describing one active stage sprite (`#1005`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite semantic tag |
| `x` | `float` | logical X position |
| `y` | `float` | logical Y position |
| `hitbox` | `Rect2f` | resolved stage hitbox rectangle |
| `wasdActive` | `boolean` | `true` if WASD movement is currently attached |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteRow(String tag, float x, float y, Rect2f hitbox, boolean wasdActive)` | – | `tag`<br>`x`<br>`y`<br>`hitbox`<br>`wasdActive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `Rect2f hitbox()` | – | – | – | – |
| `boolean wasdActive()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator`

```text
static final class QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator
```

Runs unified automated verification across `FULL_DEMO`, `MINIMAL`, and the Snow White demo directory, summarizing results cleanly (`#1017`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaytestSuiteAggregator()` | Creates a `PlaytestSuiteAggregator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult> runReferencePlaytests(Path tempDir, Path demoProjectDir)` | Verifies `FULL_DEMO`, `MINIMAL`, and optionally `demoProjectDir` in one consolidated playtest suite (`#1017`). | `tempDir`: temporary workspace root for generated templates<br>`demoProjectDir`: optional Snow White demo directory (nullable) | immutable list of `ProjectPlaytestResult` | `IOException`: if template generation fails |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult`

```text
static final record QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult
```

Aggregated single-template playtest verification record (`#1017`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | project/template label |
| `lintErrors` | `int` | fatal lint error count |
| `lintWarns` | `int` | lint warning count |
| `endedClean` | `boolean` | `true` when automated playthrough completed cleanly |
| `steps` | `int` | executed steps count |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectPlaytestResult(String name, int lintErrors, int lintWarns, boolean endedClean, int steps)` | – | `name`<br>`lintErrors`<br>`lintWarns`<br>`endedClean`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Returns whether the reference project passed lint cleanly and ended cleanly. | – | `true` when 0 errors and clean completion | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `int lintWarns()` | – | – | – | – |
| `boolean endedClean()` | – | – | – | – |
| `int steps()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge`

```text
static final class QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge
```

Formats non-intrusive Studio Hub compatibility notices comparing a project's authored engine version with the running Studio version (`#0989`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectVersionCompatibilityBadge()` | Creates a `ProjectVersionCompatibilityBadge`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatNotice(String projectVersion, String studioVersion)` | Formats compatibility comparison status label (`#0989`). | `projectVersion`: project authored engine version (nullable)<br>`studioVersion`: running Studio version (defaults to `EngineVersion#VERSION` if null) | readable compatibility string | – |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker`

```text
static final class QualityAssuranceAndReleaseServices.RepositoryLinkChecker
```

Validates local relative hyperlinks inside Markdown and HTML documentation files (`#0986`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RepositoryLinkChecker()` | Creates a `RepositoryLinkChecker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink> checkRelativeLinks(Path repoRoot, List<Path> docFiles)` | Verifies all local relative links across `docFiles` exist on disk (`#0986`). | `repoRoot`: repository root path (must not be `null`)<br>`docFiles`: list of Markdown/HTML files to audit | immutable list of unresolved local relative links (empty when healthy) | `IOException`: if reading a doc file fails |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink`

```text
static final record QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink
```

Broken link entry reported by `RepositoryLinkChecker` (`#0986`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | document containing the link |
| `target` | `String` | unresolved relative link target |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BrokenLink(String sourceFile, String target)` | – | `sourceFile`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter`

```text
static final class QualityAssuranceAndReleaseServices.RoadmapProgressReporter
```

Parses `ZIELE.md` checklist counts by priority and formats Markdown progress tables for `CHANGELOG_DEV.md` (`#0982`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapProgressReporter()` | Creates a `RoadmapProgressReporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary summarizeZieleMarkdown(Path zielePath)` | Summarizes completed vs. open checklist goals in `zielePath` (`#0982`). | `zielePath`: path to `ZIELE.md` | immutable `RoadmapSummary` | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary`

```text
static final record QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary
```

Aggregated priority progress statistics (`#0982`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `completedByPriority` | `Map<String, Integer>` | completed count keyed by priority (`P0..P5`) |
| `openByPriority` | `Map<String, Integer>` | open count keyed by priority (`P0..P5`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapSummary(Map<String, Integer> completedByPriority, Map<String, Integer> openByPriority)` | Defensively copies summary maps into immutable maps. | `completedByPriority`<br>`openByPriority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatMarkdownTable()` | Formats summary counts as a Markdown table (`#0982`). | – | Markdown progress table | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> completedByPriority()` | – | – | – | – |
| `Map<String, Integer> openByPriority()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ScreenshotFormatExporter`

```text
static final class QualityAssuranceAndReleaseServices.ScreenshotFormatExporter
```

Exports Window B framebuffers cleanly as either lossless PNG or compact JPEG web preview without `java.awt` (`#1011`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenshotFormatExporter()` | Creates a `ScreenshotFormatExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] exportLosslessPng(int width, int height, byte[] rgba)` | Encodes RGBA8 pixels losslessly as PNG via STB (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array | PNG bytes | – |
| `static byte[] exportCompactJpegPreview(int width, int height, byte[] rgba, int quality)` | Encodes RGBA8 pixels compactly as JPEG via LWJGL `STBImageWrite` (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array<br>`quality`: JPEG quality in `1..100` | compact JPEG bytes | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState`

```text
static final class QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState
```

Captures ready Studio layout state automatically saved right after creating a new project (`#1010`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioNewProjectAutoLayoutState()` | Creates a `StudioNewProjectAutoLayoutState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout prepareNewProjectLayout(Path projectDir)` | Scans and validates `projectDir` immediately after project creation so Studio stays immediately playable in Window B without manual restart (`#1010`). | `projectDir`: newly generated project root | `ReadyLayout` status | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout`

```text
static final record QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout
```

Post-creation Studio readiness summary (`#1010`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectDir` | `Path` | created project root |
| `lintClean` | `boolean` | `true` when initial scan/lint has 0 errors |
| `explorerExpanded` | `boolean` | whether left explorer panel opened on project files |
| `activeTab` | `String` | selected Studio tab identifier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadyLayout(Path projectDir, boolean lintClean, boolean explorerExpanded, String activeTab)` | – | `projectDir`<br>`lintClean`<br>`explorerExpanded`<br>`activeTab` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectDir()` | – | – | – | – |
| `boolean lintClean()` | – | – | – | – |
| `boolean explorerExpanded()` | – | – | – | – |
| `String activeTab()` | – | – | – | – |

## `ReachableReleasePacker`

```text
final class ReachableReleasePacker
```

Release-Packer mit erreichbarkeitsbasiertem Asset-Ausschluss (`#5651`). Ermittelt mit `AssetReachability` ausgehend von den Skripten, die das Einstiegslabel des Projekts (`entryLabel` in `project.vjava.json`, Standard `start`) definieren, alle erreichbaren Assets und packt per `VpakArchiver#packExcluding` alle übrigen Assets nicht in das `.vpak`. Der Bericht listet jede ausgeschlossene Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey)` | Packt ein Projekt ohne unreferenzierte Assets; Einstiegsskripte folgen dem Einstiegslabel. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt) | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern oder wenn kein Skript das Einstiegslabel definiert |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey, Collection<String> entryScripts)` | Packt ein Projekt ohne unreferenzierte Assets, ausgehend von expliziten Einstiegsskripten. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt)<br>`entryScripts`: projektrelative Einstiegsskripte | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern |

## `ReachableReleasePacker.Result`

```text
static final record ReachableReleasePacker.Result
```

Ergebnis eines Release-Packlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<VpakArchiver.VpakEntryInfo>` | gepackte Einträge des Archivs |
| `report` | `AssetReachability.Report` | Erreichbarkeitsbericht mit den ausgeschlossenen Assets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<VpakArchiver.VpakEntryInfo> entries, AssetReachability.Report report)` | – | `entries`<br>`report` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VpakArchiver.VpakEntryInfo> entries()` | – | – | – | – |
| `AssetReachability.Report report()` | – | – | – | – |

## `RenderParityReport`

```text
final class RenderParityReport
```

Render-Paritätsbericht (`#5510`): vergleicht Pixelpuffer eines Backends mit einem Referenzbild und erzeugt einen HTML-Bericht, in dem abweichende Backends rot markiert sind. Pixel werden als ARGB-`int`-Arrays verglichen, also ohne `javax.imageio`. Eine Abweichung liegt vor, wenn ein Pixel in einem Kanal um mehr als die Toleranz vom Referenzwert abweicht. Die Klasse liefert nur den Vergleich und den Bericht. Die Screenshots aller Backends in CI und ein echter GLES-Lauf sind hier nicht enthalten; das Akzeptanzkriterium braucht diese Eingaben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderParityReport.Result compare(String backend, int[] reference, int[] actual, int tolerance)` | Vergleicht den Pixelpuffer eines Backends mit der Referenz. | `backend`: Name des Backends<br>`reference`: Referenz-Pixel im ARGB-Format<br>`actual`: Pixel des Backends, gleiche Länge wie die Referenz<br>`tolerance`: größte erlaubte Kanalabweichung je Pixel (0 bis 255) | Vergleichsergebnis | `IllegalArgumentException`: wenn die Längen nicht übereinstimmen oder die Toleranz außerhalb liegt |
| `static String toHtml(List<RenderParityReport.Result> results)` | Erzeugt den HTML-Bericht. | `results`: Vergleichsergebnisse aller Backends | vollständiges HTML-Dokument; abweichende Zeilen tragen die Klasse `fail` (rot) | – |
