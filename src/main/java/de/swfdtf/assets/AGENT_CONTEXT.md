# Package `de.swfdtf.assets` — AGENT_CONTEXT

## Zweck des Pakets
Asset-Datenbank und Importpipeline für KAGAYAKI v2.x (P0-Welle 4, `#5622`–`#5627`): stabile UUIDv7-Asset-GUIDs in
`.vmeta`-Sidecars (umbenennungs-/verschiebefeste Skriptreferenzen `guid:<uuid>`), eine transaktionale,
absturzsichere Import-Datenbank unter `.kagayaki/import.db`, ein deterministischer Importer-Vertrag
(`AssetImporter` → `ImportContext` → `ImportResult`), ein Abhängigkeitsgraph mit transitiver, minimaler Invalidierung
und Early Cutoff, referenzgezählte asynchrone Asset-Handles mit Leak-Prüfung sowie ein Prioritäts-I/O-Planer mit
begrenzten Plattenzugriffen. Reines Java (`java.base`), kein AWT/ImageIO, keine nativen Abhängigkeiten.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.state` (`ContentHash` als BLAKE3-Inhaltsadresse für Quell-, Einstellungs- und Artefakt-Hashes; `Blake3` für `ImportResult.fingerprint()`)
- `de.swfdtf.audio` (`AudioDecoder`, `LoudnessMeter`, `TruePeakLimiter` für `AudioImporter`/`FlacDecoder`)
- `de.swfdtf.parser` (`VJavaAst`, `ScriptRuntime` mit `PreloadHandler` für Manifest/Preload)
- Externe Programme zur Laufzeit (optional): `ffmpeg`/`ffprobe` für Video, MP3-Dekodierung und Vorbis/Opus-Kodierung.
- Externe Bibliotheken: keine (nur `java.base`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `AssetGuid` | `record` | UUIDv7-GUID (RFC 9562, monotoner Zähler je Millisekunde), vorzeichenlose Ordnung, `parse`/`timestampMillis` (`#5623`). |
| `AssetMeta` | `record` | Inhalt einer `.vmeta`-Sidecar (GUID, Importer-ID, Einstellungen), deterministisches Textformat, atomares Schreiben (`#5623`). |
| `AssetGuidIndex` | `final class` | Sidecar-Index eines Projektordners: legt fehlende `.vmeta` an, löst `guid:`-Referenzen auf, verschiebt Quelle + Sidecar, ordnet verwaiste Sidecars per Inhalts-Hash neu zu, vergibt Kopien neue GUIDs (`#5623`). |
| `AssetGuidIndex.ScanReport` | `record` | Ergebnis eines Scans (`created`, `relinked`, `duplicated`, `orphaned`). |
| `ImportSettings` | `final class` | Unveränderliche, sortierte Importeinstellungen mit kanonischer Byte-Form und BLAKE3-Hash (`#5623`, `#5624`). |
| `DurableKvStore` | `final class` | Absturzsicherer Key-Value-Store (Append-Log mit CRC32C-Transaktionsdatensätzen, `force` als Commit-Punkt, Tail-Abschneiden bei Recovery, atomare Snapshot-Kompaktierung) — MVStore-Ersatz (`#5622`). |
| `DurableKvStore.Transaction` | `final class` | Gepufferte, atomare Schreibtransaktion (`put`/`delete`/`commit`/`rollback`). |
| `ImportRecord` | `record` | DB-Eintrag: GUID, Quellpfad, Importer-ID/-Version, Einstellungs-/Quell-Hash, Artefakt-Hashes; Binärkodierung (`#5622`). |
| `ImportDatabase` | `final class` | Transaktionale Import-Datenbank unter `.kagayaki/import.db` auf `DurableKvStore` (`#5622`). |
| `ImportDatabase.Batch` | `final class` | Atomarer Schreib-Batch über beliebig viele `ImportRecord`s. |
| `AssetImporter` | `interface` | Deterministischer Importer-Vertrag (reine Funktion, Ausgabe nur über `ImportContext`) inkl. `execute(...)` (`#5624`). |
| `ImportContext` | `final class` | Einziger Ausgabekanal: validierte, eindeutige Artefaktnamen, deklarierte Abhängigkeiten, Versiegelung nach dem Lauf (`#5624`, `#5625`). |
| `ImportResult` | `record` | Kanonisches Importergebnis (sortierte Artefakte/Abhängigkeiten, `artifactHashes`, `fingerprint`, `toRecord`) (`#5624`). |
| `PpmTextureImporter` | `final class` | Referenz-Importer Netpbm (P2/P3/P5/P6) → `texture.rgba` mit Ganzzahl-Box-Filter-Mipmaps (`#5624`). |
| `AssetDependencyGraph` | `final class` | DAG aus Quellen, Einstellungen, Importschritten und Artefakten; zyklenfreies Einfügen, transitive topologische Invalidierung (`#5625`). |
| `AssetDependencyGraph.Kind` | `enum` | Knotenart (`SOURCE`, `SETTINGS`, `IMPORT`, `ARTIFACT`). |
| `AssetDependencyGraph.Node` | `record` | Graphknoten (`kind`, `guid`, `name`) mit Fabriken `source`/`settings`/`importOf`/`artifact`. |
| `SourceAsset` | `record` | Momentaufnahme einer Quelle (GUID, Pfad, Importer-ID, Einstellungen, Bytes) als Pipeline-Eingabe (`#5625`). |
| `AssetImportPipeline` | `final class` | Inkrementelle Pipeline: Änderungserkennung gegen die DB, minimale Reimporte in topologischer Reihenfolge mit Early Cutoff, ein atomarer Batch pro Lauf (`#5622`, `#5624`, `#5625`). |
| `AssetCache` | `final class` | Referenzgezählter asynchroner Asset-Cache (ein Ladevorgang je GUID, Entladen beim letzten Release, Leak-Prüfung `orphanedResources`) (`#5626`). |
| `AssetHandle` | `final class` | Handle mit Ladezustand, Fehler, `await`, Callbacks, nicht blockierendem `getNow`, `retain`/`release` (`#5626`). |
| `AssetHandle.State` | `enum` | `LOADING`, `READY`, `FAILED`, `RELEASED`. |
| `AssetIoScheduler` | `final class` | Prioritäts-I/O-Planer: FIFO je Klasse, höchste Klasse zuerst, begrenzte Lese-Worker, Dekodierung auf separatem Executor (`#5627`). |
| `AssetIoScheduler.Priority` | `enum` | `IMMEDIATE`, `SCENE`, `PREFETCH`, `BACKGROUND`. |
| `AssetIoScheduler.IoRead` | `@FunctionalInterface` | Lesevorgang eines Auftrags (`byte[] read() throws IOException`). |
| `ContentHasher` | `final class` | BLAKE3 über Memory-Mapping und parallele Baumverarbeitung (1-MiB-Blätter, bitidentisch zu `Blake3`), `hash(byte[]/ByteBuffer/Path)` (`#5628`). |
| `DebouncedReimporter` | `final class` | `WatchService`-Überwachung, 300-ms-Bündelung, Reimport nur bei geändertem Inhalts-Hash, ein Callback je Ereignisserie (`#5629`). |
| `ArtifactCache` | `final class` | Inhaltsadressierter Artefakt-Cache unter `.kagayaki/cache` (Einträge nach Cache-Schlüssel, Blobs nach Hash), von `AssetImportPipeline.useArtifactCache` genutzt (`#5630`). |
| `ImportPreset` | `record` | Benanntes Preset aus `ImportSettings` (`#5632`). |
| `ImportPresetRules` | `final class` | Glob-Regeln `assets/bg/** -> preset:background`, wirksame Einstellungen = Presets, überschrieben von `.vmeta`-Werten (`#5632`). |
| `TiledMap` | `record` | Modell einer Tiled-Karte (Tilesets, Kachel-/Objekt-/Bild-/Gruppenebenen, Flip-Flags, Eigenschaften) mit kanonischer TMJ-Serialisierung (`#5635`). |
| `TiledMapReader` | `final class` | Liest TMX und TMJ (CSV, Base64, zlib, gzip, externe Tilesets) (`#5635`). |
| `TiledMapImporter` | `final class` | Importer `kagayaki.map.tiled` → Artefakt `map.tmj` (`#5635`). |
| `TiledMapRenderer` | `final class` | Software-Renderer mit Tiled-Platzierungs-/Flip-Regeln, Ausgabe `TileImage` (`#5635`). |
| `TileImage` | `record` | ARGB-CPU-Bild, `fromKtex` dekodiert `texture.rgba` (`#5635`). |
| `Moc3Importer` | `final class` | Importer `kagayaki.model.moc3`: moc3-Header + `model3.json`, Versionsprüfung, Parameter/Parts/Drawables → `model.meta` (`#5636`). |
| `Moc3Model` | `record` | Extrahierte Cubism-Metadaten, `toSettings()` / `applyTo(AssetMeta)` für die `.vmeta` (`#5636`). |
| `FfmpegBridge` | `final class` | Prozessbrücke zu `ffmpeg`/`ffprobe` (ohne Shell, Zeitlimit, Ausgabedeckel), `discover()`, `frameRate`, `keyframeTimes` (`#5637`, `#5638`). |
| `VideoImporter` | `final class` | Importer `kagayaki.video.webm`: beliebiges Video → VP9/WebM + Opus, CFR-gerundete Bildrate, Keyframes exakt im 2-s-Raster (`#5638`). |
| `FlacDecoder` | `final class` | Reiner Java-FLAC-Decoder (Constant/Verbatim/Fixed/LPC, Rice, Stereo-Zerlegungen) (`#5637`). |
| `AudioImporter` | `final class` | Importer `kagayaki.audio.normalized`: WAV/FLAC/MP3/Ogg → EBU-R128-normalisiert (BGM −16, SE −20, VOICE −19 LUFS), True-Peak-Limiter, Ausgabe Vorbis/Opus (ffmpeg) oder PCM-WAV (`#5637`). |
| `AudioImporter.Category` / `AudioImporter.Normalized` | `enum` / `record` | Kategorie mit Ziel-Lautheit bzw. Normalisierungsergebnis. |
| `ImportWarning` | `record` | Importwarnung (`MISSING_REF`, Pfad, Quellstelle, Quelle) (`#5640`). |
| `MissingReferenceScanner` | `final class` | Prüft glTF/GLB, Tiled (TMX/TMJ, externe Tilesets) und Live2D `model3.json` auf fehlende Dateien; `FileAccess`-Schnittstelle (`#5640`). |
| `ReferenceCheckedImporter` | `final class` | Importer-Dekorator, legt Warnungen als Artefakt `import.warnings` ab (`#5640`). |
| `AssetMemoryBudget` | `final class` | Kategorie-Speicherbudget (Textur/Audio/Mesh) über `AssetCache`: LRU-Verdrängung, Schutz aktiver Handles, nie über Limit (`#5643`). |
| `SceneAssetManifest` | `final class` | Statisches Manifest je Szene (Label) aus Skript-ASTs (`scene`/`show`/`play`/`queue`/`voice`) (`#5642`). |
| `SceneAssetSwitcher` | `final class` | Lädt/entlädt gesammelt beim Szenenwechsel und implementiert `ScriptRuntime.PreloadHandler` für `preload` (`#5642`, `#5644`). |
| `AtomicArtifactWriter` (+ `Stage`, `Probe`) | `final class` | Atomares Schreiben: Staging-Datei, `force`, `ATOMIC_MOVE`; Fehlerinjektion je Block/Stufe, `sweepStale` für Reste abgebrochener Prozesse; vom `ArtifactCache` genutzt (`#5647`). |
| `AssetRenamer` (+ `RenameReport`) | `final class` | GUID-basiertes Umbenennen: schreibt vollständig quotierte Pfadliterale in `.vjava`/`.scene`/`.vscene`/`.json`/`.tmj` atomar um und verschiebt Quelle + `.vmeta`, Rollback bei Fehlern (`#5648`). |
| `AssetReachability` (+ `Report`) | `final class` | Erreichbarkeitsanalyse ab Einstiegsskripten (Include, Label-Sprünge, Literale, `guid:`, transitive Textassets); liefert erreichbare/ausgeschlossene Assets (`#5651`). |
| `TiledObjectComponentMapper` (+ `MappingRule`, `MappedComponent`, `MappedEntity`) | `final class` | Bildet Tiled-Objektklassen und benutzerdefinierte Eigenschaften per Zuordnungstabelle auf typisierte Komponenten ab (`#5658`). |
| `TiledInfiniteMapStreamer` (+ `ChunkKey`, `TiledChunk`) | `final class` | Zerlegt unendliche TMJ/TMX-Karten in `KTC1`-Chunks und streamt kamerabasiert mit LRU-Speicherlimit (`#5659`). |
| `TiledTileExtensions` (+ `AnimationFrame`, `TileAnimation`, `WangColor`, `WangTile`, `WangSet`, `TilesetExtensions`) | `final class` | Parst Tiled-Kachelanimationen und Wang-Sets aus TSX/TMX/TSJ/TMJ inkl. Laufzeit-Abfrage und Autotiling (`#5660`). |
| `TiledTemplateResolver` (+ `ObjectTemplate`) | `final class` | Löst Tiled-Objektvorlagen (`.tx`/`.tj`) auf; lokale Attribute und Eigenschaften überschreiben Vorlagenwerte (`#5661`). |
| `AudioLoopDetector` (+ `LoopPoints`) | `final class` | Erkennt WAV-`smpl`-Chunks und Ogg-Tags `LOOPSTART`/`LOOPLENGTH`/`LOOPEND`, speichert in `ImportSettings` und loopt per Kreuzblende (`#5668`). |
| `AudioLoudnessReport` (+ `TrackInput`, `TrackReport`, `Report`) | `final class` | Misst LUFS, LRA (EBU Tech 3342) und True Peak je Track und markiert Überschreitungen über −1 dBTP als Warnung (`#5669`). |
| `VoiceAssetMapper` (+ `DialogueLineRef`, `ParsedVoiceFile`, `VoiceAssignment`, `MappingReport`) | `final class` | Ordnet Voice-Dateien per konfigurierbarem Namensmuster automatisch Dialogzeilen und Sprechern zu (`#5670`). |
| `VoiceSilenceTrimmer` (+ `TrimResult`) | `final class` | Trimmt führende/nachlaufende Stille anhand dBFS-Schwelle mit Sicherheitsrand und Hann-Fade (`#5671`). |
| `RemoteArtifactCache` (+ `CacheServer`) | `final class` | HTTP-Client und eingebetteter Loopback-Server für geteilte Team-Artefakt-Caches mit BLAKE3-Prüfung (`#5682`). |
| `ArtifactCacheGc` (+ `GcReport`) | `final class` | Größenbasierte LRU-Bereinigung für `.kagayaki/cache` inkl. `cache gc --max <size>`-CLI (`#5683`). |
| `CompositeCacheKey` (+ `Factor`) | `final class` | Zusammengesetzter BLAKE3-Cache-Schlüssel aus Quelle, Einstellungen, Importer, Zielplattform und Abhängigkeiten mit Einzel-Faktor-Vergleich (`#5684`). |
| `ImporterDeterminismChecker` (+ `CheckReport`) | `final class` | Führt einen `AssetImporter` mehrfach aus und meldet Abweichungen in Artefakten oder Abhängigkeiten (`#5685`). |
| `ResumableImportRunner` (+ `RunReport`) | `final class` | Abbrechbarer Batch-Import mit atomarer Fortschrittsdatei `.kagayaki/import.progress` zum Fortsetzen ab Restmenge (`#5687`). |
| `ImportCycleDetector` (+ `ImportCycleException`) | `final class` | Deterministische Zykluserkennung in Importketten mit vollständigem Zykluspfad (`#5688`). |
| `AssetReferenceRegistry` (+ `Strength`, `AssetReference`) | `final class` | Unterscheidet harte (sofort geladene) und weiche (erst bei Bedarf geladene) Asset-Referenzen (`#5689`). |
| `ChunkAssignmentRules` | `final class` | Glob-basierte Zuordnung von Assets zu Download-/Archiv-Chunks (`#5690`). |
| `ByteLoadProgressEstimator` | `final class` | Byte- und dekodierkostengewichteter, monotoner Ladefortschrittsschätzer (`#5696`). |
| `AssetMetaMigrator` (+ `MigrationResult`, `ProjectReport`) | `final class` | Atomare Schema-Migration von `.vmeta`-Sidecars von v1 nach v2 inkl. Schlüssel-Umbenennung und Änderungsprotokoll (`#5698`). |
| `AssetRuleValidator` (+ `AssetDescriptor`, `Violation`, `ValidationReport`, `RuleCheck`, `AssetRule`) | `final class` | Konfigurierbare Asset-Regeln (`max-size`, `aspect-ratio`, `naming`) per Glob-Muster (`#5705`). |
| `ChapterSizeReport` (+ `AssetSizeEntry`, `Report`) | `final class` | Größenbericht nach Kapitel, Asset-Typ und Sprache inkl. Build-Delta (`#5707`). |

## Öffentliche API-Signaturen

### `AssetGuid`
```java
public record AssetGuid(UUID uuid) implements Comparable<AssetGuid> {
    public static AssetGuid newGuid()               // UUIDv7, monoton steigend
    public static AssetGuid parse(String text)
    public int version()
    public long timestampMillis()
}
```

### `AssetMeta`
```java
public record AssetMeta(AssetGuid guid, String importerId, ImportSettings settings) {
    public static final String SIDECAR_EXTENSION = ".vmeta";
    public static final String FORMAT_HEADER = "# KAGAYAKI asset meta v1";
    public static Path sidecarOf(Path source)       // park.png -> park.png.vmeta
    public static boolean isSidecar(Path path)
    public String toText()
    public static AssetMeta parse(String text)
    public static AssetMeta read(Path sidecar) throws IOException
    public void write(Path sidecar) throws IOException   // temp + ATOMIC_MOVE
}
```

### `AssetGuidIndex`
```java
public final class AssetGuidIndex {
    public static final String REFERENCE_PREFIX = "guid:";
    public AssetGuidIndex(Path root, Function<Path, String> importerIdResolver)
    public ScanReport scan() throws IOException
    public void moveAsset(Path fromRelative, Path toRelative) throws IOException
    public Optional<AssetGuid> guidOf(Path relativePath)
    public Optional<Path> pathOf(AssetGuid guid)
    public Optional<AssetMeta> metaOf(AssetGuid guid)
    public String referenceOf(Path relativePath)    // "guid:<uuid>"
    public Optional<Path> resolve(String reference)
    public Path root()
    public int size()
    public record ScanReport(List<Path> created, List<Path> relinked, List<Path> duplicated, List<Path> orphaned)
}
```

### `ImportSettings`
```java
public final class ImportSettings {
    public static final ImportSettings EMPTY;
    public static ImportSettings of(Map<String, String> values)
    public ImportSettings with(String key, String value)
    public String get(String key, String defaultValue)
    public int getInt(String key, int defaultValue)
    public boolean getBoolean(String key, boolean defaultValue)
    public SortedMap<String, String> asMap()
    public byte[] canonicalBytes()                  // "key=value\n", sortiert, UTF-8
    public ContentHash hash()
}
```

### `DurableKvStore`
```java
public final class DurableKvStore implements AutoCloseable {
    public static DurableKvStore open(Path file) throws IOException
    public Optional<byte[]> get(String key)
    public List<String> keys()
    public int size()
    public Transaction begin()
    public long logSizeBytes() throws IOException
    public long discardedTailBytes()                // beim Öffnen verworfener, abgerissener Rest
    public void compact() throws IOException
    public void close() throws IOException
    public final class Transaction {
        public Transaction put(String key, byte[] value)
        public Transaction delete(String key)
        public int size()
        public void commit() throws IOException
        public void rollback()
    }
}
```

### `ImportRecord`
```java
public record ImportRecord(AssetGuid guid, String sourcePath, String importerId, int importerVersion,
        ContentHash settingsHash, ContentHash sourceHash, SortedMap<String, ContentHash> artifacts) {
    public boolean isUpToDate(int currentImporterVersion, ContentHash currentSettingsHash,
            ContentHash currentSourceHash)
    public byte[] encode()
    public static ImportRecord decode(byte[] data)
}
```

### `ImportDatabase`
```java
public final class ImportDatabase implements AutoCloseable {
    public static final String RELATIVE_PATH = ".kagayaki/import.db";
    public static ImportDatabase open(Path projectRoot) throws IOException
    public static ImportDatabase openFile(Path dbFile) throws IOException
    public Optional<ImportRecord> get(AssetGuid guid)
    public List<ImportRecord> records()
    public int size()
    public Batch begin()
    public void compact() throws IOException
    public long discardedTailBytes()
    public void close() throws IOException
    public static final class Batch {
        public Batch put(ImportRecord record)
        public Batch remove(AssetGuid guid)
        public int size()
        public void commit() throws IOException
        public void rollback()
    }
}
```

### `AssetImporter`, `ImportContext`, `ImportResult`
```java
public interface AssetImporter {
    String id();
    int version();
    void importAsset(byte[] source, ImportSettings settings, ImportContext context);
    static ImportResult execute(AssetImporter importer, AssetGuid guid, byte[] source, ImportSettings settings)
}

public final class ImportContext {
    public ImportContext(AssetGuid guid)
    public AssetGuid guid()
    public void writeArtifact(String name, byte[] data)   // [a-z0-9._/-], eindeutig
    public void dependsOn(AssetGuid other)
    public boolean isSealed()
}

public record ImportResult(AssetGuid guid, String importerId, int importerVersion, ContentHash sourceHash,
        ContentHash settingsHash, SortedMap<String, byte[]> artifacts, SortedSet<AssetGuid> dependencies) {
    public byte[] artifact(String name)
    public SortedMap<String, ContentHash> artifactHashes()
    public ContentHash fingerprint()
    public ImportRecord toRecord(String sourcePath)
}
```

### `PpmTextureImporter`
```java
public final class PpmTextureImporter implements AssetImporter {
    public static final String ID = "kagayaki.texture.netpbm";
    public static final String ARTIFACT = "texture.rgba";   // "KTEX", w, h, mips (LE) + RGBA8-Mipkette
    public PpmTextureImporter()
}
```

### `AssetDependencyGraph`
```java
public final class AssetDependencyGraph {
    public enum Kind { SOURCE, SETTINGS, IMPORT, ARTIFACT }
    public record Node(Kind kind, AssetGuid guid, String name) implements Comparable<Node> {
        public static Node source(AssetGuid guid)
        public static Node settings(AssetGuid guid)
        public static Node importOf(AssetGuid guid)
        public static Node artifact(AssetGuid guid, String name)
    }
    public AssetDependencyGraph()
    public void addNode(Node node)
    public void addEdge(Node from, Node to)          // to hängt von from ab; Zyklus -> IllegalArgumentException
    public void replaceInputs(Node target, Collection<Node> newInputs)
    public void removeEdge(Node from, Node to)
    public void removeNode(Node node)
    public boolean contains(Node node)
    public Set<Node> dependentsOf(Node node)
    public Set<Node> inputsOf(Node node)
    public int nodeCount()
    public int edgeCount()
    public List<Node> invalidate(Collection<Node> changed)            // transitive Hülle, topologisch
    public List<AssetGuid> importsAffectedBy(Collection<Node> changed)
}
```

### `SourceAsset` & `AssetImportPipeline`
```java
public record SourceAsset(AssetGuid guid, String path, String importerId, ImportSettings settings, byte[] bytes) {
}

public final class AssetImportPipeline {
    public AssetImportPipeline(ImportDatabase database, AssetDependencyGraph graph,
            Function<AssetGuid, SourceAsset> sources)
    public void registerImporter(AssetImporter importer)
    public void addImportListener(Consumer<List<String>> listener)          // Quellpfade nach Commit (#1251)
    public List<AssetGuid> importAll(Collection<AssetGuid> guids) throws IOException
    public List<AssetGuid> reimportChanged(Collection<AssetGuid> changed) throws IOException
    public Optional<ImportResult> latestResult(AssetGuid guid)
    public List<AssetGuid> importHistory()
    public AssetDependencyGraph graph()
}
```

### `AssetCache` & `AssetHandle`
```java
public final class AssetCache<T> {
    public AssetCache(Executor loadExecutor, Function<AssetGuid, T> loader, Consumer<? super T> unloader)
    public AssetHandle<T> acquire(AssetGuid guid)    // blockiert nie
    public int referenceCount(AssetGuid guid)
    public int size()
    public int residentCount()
    public long loadCount()
    public long unloadCount()
    public List<AssetGuid> orphanedResources()       // Leak-Prüfung
}

public final class AssetHandle<T> implements AutoCloseable {
    public enum State { LOADING, READY, FAILED, RELEASED }
    public AssetGuid guid()
    public State state()
    public boolean isReady()
    public T getNow()                                 // null solange nicht READY
    public Optional<Throwable> error()
    public T await() throws InterruptedException, ExecutionException
    public T await(Duration timeout) throws InterruptedException, ExecutionException, TimeoutException
    public AssetHandle<T> onReady(Consumer<? super T> callback)
    public AssetHandle<T> onError(Consumer<? super Throwable> callback)
    public AssetHandle<T> retain()
    public void release()                             // idempotent; letzter Release entlädt
    public boolean isReleased()
    public void close()
}
```

### `AssetIoScheduler`
```java
public final class AssetIoScheduler implements AutoCloseable {
    public enum Priority { IMMEDIATE, SCENE, PREFETCH, BACKGROUND }
    @FunctionalInterface
    public interface IoRead { byte[] read() throws IOException; }
    public AssetIoScheduler(int maxConcurrentReads, Executor decodeExecutor)
    public CompletableFuture<byte[]> submitRead(Priority priority, IoRead read)
    public <T> CompletableFuture<T> submit(Priority priority, IoRead read, Function<byte[], T> decoder)
    public int queuedCount(Priority priority)
    public int queuedCount()
    public int maxObservedConcurrentReads()
    public long completedReads()
    public void close()                               // wartende Aufträge -> CancellationException
}
```

### `ContentHasher`, `DebouncedReimporter`, `ArtifactCache`
```java
public final class ContentHasher implements AutoCloseable {
    public ContentHasher()                                   // alle Kerne, 1-MiB-Blätter
    public ContentHasher(int parallelism, int leafChunks)    // leafChunks: Zweierpotenz
    public ContentHash hash(byte[] data)
    public ContentHash hash(ByteBuffer buffer)
    public ContentHash hash(Path file) throws IOException    // abschnittsweise gemappt
}
public final class DebouncedReimporter implements AutoCloseable {
    public static final Duration DEFAULT_WINDOW;             // 300 ms
    public DebouncedReimporter(Path root, Duration window, Consumer<List<Path>> reimport)
    public void start() throws IOException                   // Basis-Hashes + WatchService
    public void notifyChanged(Path file)
    public int reimportCount()
}
public final class ArtifactCache {
    public ArtifactCache(Path projectRoot) throws IOException
    public static ContentHash keyOf(String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash)
    public Optional<ImportResult> load(AssetGuid guid, String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash)
    public void store(ImportResult result) throws IOException
    public long hits() / misses() / stores()
}
// AssetImportPipeline: public void useArtifactCache(ArtifactCache cache)
```

### `ImportPresetRules`
```java
public record ImportPreset(String name, ImportSettings settings)
public final class ImportPresetRules {
    public static ImportPresetRules parse(String text)       // preset.<n>.<k> = v · rule <glob> -> preset:<n>
    public void definePreset(ImportPreset preset)
    public void addRule(String glob, String presetName)
    public List<String> matchingPresets(String relativePath)
    public ImportSettings effective(String relativePath, ImportSettings metaSettings)  // .vmeta überschreibt
    public ImportSettings effective(String relativePath, AssetMeta meta)
}
```

### Tiled und Moc3
```java
public final class TiledMapReader { public static TiledMap read(byte[] source, Function<String, byte[]> resolver) }
public final class TiledMapImporter implements AssetImporter {   // ID "kagayaki.map.tiled", Artefakt "map.tmj"
    public TiledMapImporter(); public TiledMapImporter(Function<String, byte[]> externalTilesetResolver)
}
public final class TiledMapRenderer { public static TileImage render(TiledMap map, Function<String, TileImage> images) }
public final class Moc3Importer implements AssetImporter {       // ID "kagayaki.model.moc3", Artefakt "model.meta"
    public Moc3Importer(); public Moc3Importer(Function<String, byte[]> mocResolver)
    public static Moc3Model extract(byte[] mocOrModel3Json, Function<String, byte[]> resolver)
}
```

### `AtomicArtifactWriter`, `AssetRenamer`, `AssetReachability` (P1-14/15)
```java
public final class AtomicArtifactWriter {
    public enum Stage { CHUNK_WRITTEN, BEFORE_MOVE, AFTER_MOVE }
    @FunctionalInterface public interface Probe { void reached(Stage stage, Path target, long bytesWritten) throws IOException; }
    public AtomicArtifactWriter(Path tempDirectory) throws IOException
    public AtomicArtifactWriter(Path tempDirectory, Probe probe) throws IOException
    public void write(Path target, byte[] data) throws IOException    // Error (simulierter Kill) lässt Staging-Datei liegen
    public int sweepStale(Duration minimumAge) throws IOException
}
// ArtifactCache: ArtifactCache(Path, AtomicArtifactWriter.Probe), writer(); Staging unter .kagayaki/cache/tmp

public final class AssetRenamer {
    public AssetRenamer(AssetGuidIndex index)
    public AssetRenamer(AssetGuidIndex index, Set<String> textExtensions)
    public RenameReport rename(Path from, Path to) throws IOException
    public RenameReport rename(AssetGuid guid, Path newRelativePath) throws IOException
    public record RenameReport(AssetGuid guid, Path from, Path to, int referencesRewritten, List<Path> changedFiles)
}

public final class AssetReachability {
    public static List<String> scriptsDefiningLabel(Path projectRoot, String label)
    public static Report analyze(Path projectRoot, Collection<String> entryScripts)
    public record Report(List<String> entryScripts, List<String> reachableScripts, List<String> unreachableScripts,
            List<String> reachableAssets, List<String> excludedAssets, List<String> excludedPaths) { String toText() }
}
// tools.ReachableReleasePacker.pack(projectDir, outputVpak, key[, entryScripts]) -> Result(entries, report);
// tools.VpakArchiver.packExcluding(projectDir, outputVpak, key, excludedPaths)
```

## Architektur-Hinweise
- **MVStore-Ersatz (`#5622`)**: H2-MVStore wäre eine neue Gradle-Abhängigkeit. `DurableKvStore` bietet die benötigte
  Semantik (atomare Mehrschlüssel-Transaktionen, Dauerhaftigkeit per `FileChannel.force`, Recovery ohne Teilzustände,
  Kompaktierung per Snapshot + `ATOMIC_MOVE`) in ~400 Zeilen reinem Java. Ein Batch = ein CRC32C-geschützter
  Datensatz; abgerissene/ungültige Enden werden beim Öffnen abgeschnitten. Der gesamte Datenbestand liegt im Speicher
  (Import-Datenbanken sind klein: ein Eintrag je Quell-Asset).
- **GUID-Stabilität (`#5623`)**: Referenzen in Skripten verwenden `guid:<uuid>`. Die Neuzuordnung verwaister
  Sidecars nutzt die im `AssetGuidIndex` gemerkten Inhalts-Hashes des letzten Scans (also innerhalb einer laufenden
  Studio-Sitzung); nach einem Neustart greift sie nur, wenn die Sidecar mitverschoben wurde.
- **Determinismus (`#5624`)**: Java kann reine Funktionen nicht erzwingen; der Vertrag wird durch Kopie der Quellbytes,
  versiegelten Kontext, validierte Artefaktnamen und kanonisch sortierte Ergebnisse unterstützt. Importer sollen
  Ganzzahl-Arithmetik verwenden (siehe `PpmTextureImporter`).
- **Inkrementalität (`#5625`)**: Kanten `SOURCE/SETTINGS → IMPORT → ARTIFACT`, Asset-Abhängigkeiten als
  `IMPORT(dep) → IMPORT(asset)`. Ein abhängiger Import läuft nur, wenn eine Eingabe sich tatsächlich geändert hat
  (Artefakt-Hashes oder Abhängigkeitsmenge des Vorgängers), sonst greift Early Cutoff.
- **Threading (`#5626`, `#5627`)**: `AssetCache.acquire` und alle `AssetHandle`-Abfragen außer `await` blockieren nie.
  `AssetIoScheduler` nutzt eigene Daemon-Lese-Worker (Anzahl = Plattenslot-Limit); als `loadExecutor` eines
  `AssetCache` kann z. B. ein Adapter auf `submit(Priority.SCENE, …)` oder das Job-System dienen.
- **BLAKE3 parallel (`#5628`)**: Blätter sind ausgerichtete, vollständige Teilbäume; die linkslastige Verschmelzung
  entspricht exakt der BLAKE3-Baumregel. Die Kompressionsfunktion ist ausgerollt (lokale Variablen, konstante
  Nachrichtenindizes) und deshalb in `build.gradle` von JaCoCo ausgenommen (Sonden würden den Durchsatz mehr als
  halbieren).
- **Entprellung (`#5629`)**: Unter macOS hat das JDK nur einen Polling-`WatchService` (Abtastung 2 s mit
  `SensitivityWatchEventModifier.HIGH`); die Bündelung selbst ist unabhängig davon über `notifyChanged` testbar.
- **Cache (`#5630`)**: Die GUID ist nicht Teil des Cache-Schlüssels (Kopien teilen Einträge); Importer müssen
  deterministisch sein. Beschädigte Blobs gelten als Fehltreffer.
- **Tiled (`#5635`)**: nur orthogonale, endliche Karten; Zstandard und Bildsammlungs-Tilesets werden abgewiesen.
  Bilder der Tilesets sind eigene Assets (kein PNG-Decoder in diesem Paket).
- **Moc3 (`#5636`)**: Slot-Belegung der Section-Offset-Tabelle laut öffentlicher Format-Beschreibung, beide
  bekannten Belegungen werden gegen die Dateiinhalte validiert.
- **Atomares Schreiben (`#5647`)**: Der Cache schreibt jede Datei in `tmp/` und ersetzt das Ziel per `ATOMIC_MOVE`; der Eintrag
  wird nach allen Blobs geschrieben, ein Abbruch hinterlässt höchstens Staging-Reste (beim Öffnen > 1 min alt gelöscht).
- **Umbenennen (`#5648`)**: Erkannt werden nur vollständig quotierte Literale (`"assets/a.png"` und `"a.png"` relativ zu
  `assets/`); dynamisch zusammengesetzte Pfade und Pfade in anderen Dateitypen bleiben unverändert.
- **Erreichbarkeit (`#5651`)**: konservativ (im Zweifel behalten); Labels werden über Bezeichner/Literale im Quelltext
  verknüpft, Skripte ohne Labels gelten als global erreichbar. Unerreichbare Skripte bleiben im `.vpak`, nur ihre
  Asset-Referenzen zählen nicht.

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
