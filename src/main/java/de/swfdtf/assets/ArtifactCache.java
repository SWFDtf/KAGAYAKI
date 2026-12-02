package de.swfdtf.assets;

import de.swfdtf.state.Blake3;
import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * Inhaltsadressierter Artefakt-Cache unter {@code .kagayaki/cache} ({@code #5630}).
 *
 * <p>Der Cache-Schlüssel ist der BLAKE3-Hash über Importer-ID, Importer-Version, Quell-Hash und Einstellungs-Hash
 * ({@link #keyOf}). Unter dem Schlüssel liegt ein kleiner Eintrag (Artefaktnamen mit Hashes, Abhängigkeiten); die
 * Artefakt-Bytes selbst liegen dedupliziert als Blobs unter ihrem eigenen Inhalts-Hash. Alle Dateien schreibt der
 * {@link AtomicArtifactWriter} (Staging unter {@code tmp}, {@code force}, {@code ATOMIC_MOVE}, {@code #5647});
 * beim Lesen wird jeder Blob gegen seinen Hash geprüft, ein beschädigter Eintrag zählt als Fehltreffer und wird
 * entfernt. Importer müssen deterministisch sein (siehe {@link AssetImporter}); die GUID des Assets ist bewusst
 * nicht Teil des Schlüssels, damit Kopien derselben Datei den Cache teilen.
 * Thread-sicher (nur atomare Dateioperationen und Zähler).</p>
 */
public final class ArtifactCache {

    /** Relativer Pfad des Cache-Verzeichnisses im Projektordner. */
    public static final String RELATIVE_PATH = ".kagayaki/cache";

    private static final String HEADER = "# KAGAYAKI artifact cache v1";

    private static final Duration STALE_TEMP_AGE = Duration.ofMinutes(1);

    private final Path directory;
    private final AtomicArtifactWriter writer;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong stores = new AtomicLong();

    /**
     * Öffnet (und erzeugt bei Bedarf) den Cache eines Projekts.
     *
     * @param projectRoot Projektordner
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public ArtifactCache(Path projectRoot) throws IOException {
        this(projectRoot, AtomicArtifactWriter.Probe.NONE);
    }

    /**
     * Öffnet den Cache mit Fehlerinjektion für Abbruchtests ({@code #5647}); räumt dabei Reste abgebrochener
     * Schreibvorgänge im Staging-Verzeichnis {@code tmp} auf, die älter als eine Minute sind.
     *
     * @param projectRoot Projektordner
     * @param probe Beobachter je Schreibstufe
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public ArtifactCache(Path projectRoot, AtomicArtifactWriter.Probe probe) throws IOException {
        this.directory = Objects.requireNonNull(projectRoot, "projectRoot").resolve(RELATIVE_PATH);
        Files.createDirectories(directory.resolve("entries"));
        Files.createDirectories(directory.resolve("blobs"));
        this.writer = new AtomicArtifactWriter(directory.resolve("tmp"), probe);
        writer.sweepStale(STALE_TEMP_AGE);
    }

    /**
     * Liefert den Schreiber des Caches (Staging-Verzeichnis, Aufräumen liegengebliebener Dateien).
     *
     * @return atomarer Schreiber
     */
    public AtomicArtifactWriter writer() {
        return writer;
    }

    /**
     * Berechnet den Cache-Schlüssel eines Importlaufs.
     *
     * @param importerId Importer-ID
     * @param importerVersion Importer-Version
     * @param sourceHash Hash der Quellbytes
     * @param settingsHash Hash der Einstellungen
     * @return Schlüssel
     */
    public static ContentHash keyOf(String importerId, int importerVersion, ContentHash sourceHash,
            ContentHash settingsHash) {
        Blake3 hasher = new Blake3();
        byte[] id = importerId.getBytes(StandardCharsets.UTF_8);
        hasher.update(ByteBuffer.allocate(8).putInt(id.length).putInt(importerVersion).array(), 0, 8);
        hasher.update(id, 0, id.length);
        hasher.update(sourceHash.toBytes(), 0, 32);
        hasher.update(settingsHash.toBytes(), 0, 32);
        return ContentHash.fromBytes(hasher.digest());
    }

    /**
     * Sucht ein Importergebnis zu den gegebenen Eingaben.
     *
     * @param guid GUID, für die das Ergebnis aufgebaut wird
     * @param importerId Importer-ID
     * @param importerVersion Importer-Version
     * @param sourceHash Quell-Hash
     * @param settingsHash Einstellungs-Hash
     * @return Ergebnis bei intaktem Treffer
     */
    public Optional<ImportResult> load(AssetGuid guid, String importerId, int importerVersion,
            ContentHash sourceHash, ContentHash settingsHash) {
        Path entry = entryPath(keyOf(importerId, importerVersion, sourceHash, settingsHash));
        try {
            if (!Files.isRegularFile(entry)) {
                misses.incrementAndGet();
                return Optional.empty();
            }
            ImportResult result = readEntry(entry, guid, importerId, importerVersion, sourceHash, settingsHash);
            hits.incrementAndGet();
            return Optional.of(result);
        } catch (IOException | RuntimeException e) {
            deleteQuietly(entry);
            misses.incrementAndGet();
            return Optional.empty();
        }
    }

    /**
     * Legt ein Importergebnis im Cache ab (idempotent).
     *
     * @param result Ergebnis
     * @throws IOException bei Schreibfehlern
     */
    public void store(ImportResult result) throws IOException {
        StringBuilder text = new StringBuilder(HEADER).append('\n');
        for (var artifact : result.artifacts().entrySet()) {
            ContentHash hash = ContentHash.of(artifact.getValue());
            Path blob = blobPath(hash);
            if (!Files.isRegularFile(blob)) {
                writer.write(blob, artifact.getValue());
            }
            text.append("artifact=").append(artifact.getKey()).append('=').append(hash.toHex()).append('\n');
        }
        for (AssetGuid dependency : result.dependencies()) {
            text.append("dependency=").append(dependency).append('\n');
        }
        ContentHash key = keyOf(result.importerId(), result.importerVersion(), result.sourceHash(),
                result.settingsHash());
        writer.write(entryPath(key), text.toString().getBytes(StandardCharsets.UTF_8));
        stores.incrementAndGet();
    }

    /**
     * Liefert die Anzahl der Treffer seit dem Erzeugen dieser Instanz.
     *
     * @return Treffer
     */
    public long hits() {
        return hits.get();
    }

    /**
     * Liefert die Anzahl der Fehltreffer.
     *
     * @return Fehltreffer
     */
    public long misses() {
        return misses.get();
    }

    /**
     * Liefert die Anzahl geschriebener Einträge.
     *
     * @return Schreibvorgänge
     */
    public long stores() {
        return stores.get();
    }

    /**
     * Liefert das Cache-Verzeichnis.
     *
     * @return {@code <projekt>/.kagayaki/cache}
     */
    public Path directory() {
        return directory;
    }

    /**
     * Zählt die gespeicherten Einträge.
     *
     * @return Anzahl Einträge
     * @throws IOException bei Lesefehlern
     */
    public int entryCount() throws IOException {
        try (Stream<Path> files = Files.walk(directory.resolve("entries"))) {
            return (int) files.filter(Files::isRegularFile).count();
        }
    }

    private ImportResult readEntry(Path entry, AssetGuid guid, String importerId, int importerVersion,
            ContentHash sourceHash, ContentHash settingsHash) throws IOException {
        List<String> lines = Files.readAllLines(entry, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Unbekanntes Cache-Format");
        }
        TreeMap<String, byte[]> artifacts = new TreeMap<>();
        TreeSet<AssetGuid> dependencies = new TreeSet<>();
        for (String line : lines.subList(1, lines.size())) {
            if (line.startsWith("artifact=")) {
                String[] parts = line.substring("artifact=".length()).split("=", 2);
                byte[] data = Files.readAllBytes(blobPath(parseHash(parts[1])));
                if (!ContentHash.of(data).toHex().equals(parts[1])) {
                    throw new IOException("Blob beschädigt: " + parts[0]);
                }
                artifacts.put(parts[0], data);
            } else if (line.startsWith("dependency=")) {
                dependencies.add(AssetGuid.parse(line.substring("dependency=".length())));
            } else if (!line.isBlank()) {
                throw new IOException("Unbekannte Zeile: " + line);
            }
        }
        return new ImportResult(guid, importerId, importerVersion, sourceHash, settingsHash, artifacts,
                dependencies);
    }

    private static ContentHash parseHash(String hex) {
        byte[] bytes = new byte[32];
        if (hex.length() != 64) {
            throw new IllegalArgumentException("Ungültiger Hash: " + hex);
        }
        for (int i = 0; i < 32; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return ContentHash.fromBytes(bytes);
    }

    private Path entryPath(ContentHash key) {
        String hex = key.toHex();
        return directory.resolve("entries").resolve(hex.substring(0, 2)).resolve(hex);
    }

    private Path blobPath(ContentHash hash) {
        String hex = hash.toHex();
        return directory.resolve("blobs").resolve(hex.substring(0, 2)).resolve(hex);
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // beschädigter Eintrag bleibt liegen und wird beim nächsten Schreiben ersetzt
        }
    }

    @Override
    public String toString() {
        List<String> info = new ArrayList<>();
        info.add("hits=" + hits);
        info.add("misses=" + misses);
        info.add("stores=" + stores);
        return "ArtifactCache" + info;
    }
}
