package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.swfdtf.graphics.CompressedTextureLoader;
import de.swfdtf.graphics.PathTracedLightmapBaker;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Hintergrund-Job für GI-Lightmap-Bakes ({@code #4642}): backt eine Liste von Lightmap-Atlanten nacheinander mit
 * dem {@link PathTracedLightmapBaker}, kann pausiert, abgebrochen und später fortgesetzt werden und schreibt jedes
 * Ergebnis als KTX2 ({@code VK_FORMAT_R16G16B16A16_SFLOAT}) in ein Projektverzeichnis.
 *
 * <p>Abbruch-Sicherheit: Jeder Atlas wird zuerst in {@code <name>.ktx2.part} geschrieben und erst nach vollständigem
 * Schreiben atomar nach {@code <name>.ktx2} verschoben. Beim Abbruch (und beim Start nach einem Absturz) werden
 * {@code .part}-Dateien gelöscht, sodass nie halbfertige Dateien liegen bleiben. Ein Manifest
 * ({@value #MANIFEST}) hält je fertigem Atlas Fingerabdruck der Eingabe und SHA-256 der Datei; ein neuer Job mit
 * derselben Eingabe überspringt geprüfte Atlanten und setzt am ersten unfertigen Atlas fort (der laufende Atlas
 * wird komplett neu gebacken, die Samples sind deterministisch).</p>
 *
 * <p>Der Job läuft auf einem eigenen Daemon-Thread; Pause und Abbruch greifen zwischen zwei Sample-Blöcken.</p>
 */
public final class GiBakeJob {

    /** Dateiname des Manifests im Ausgabeverzeichnis. */
    public static final String MANIFEST = "gi-bake.manifest.json";

    private static final int VK_FORMAT_R16G16B16A16_SFLOAT = 97;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Zustand des Gesamtjobs. */
    public enum State {
        /** Noch nicht gestartet. */
        IDLE,
        /** Läuft. */
        RUNNING,
        /** Pausiert zwischen zwei Sample-Blöcken. */
        PAUSED,
        /** Abgebrochen; keine halbfertigen Dateien. */
        CANCELLED,
        /** Alle Atlanten fertig. */
        COMPLETED,
        /** Mit Fehler beendet. */
        FAILED
    }

    /** Zustand eines einzelnen Atlas. */
    public enum AtlasState {
        /** Wartet. */
        PENDING,
        /** Wird gebacken. */
        BAKING,
        /** In diesem Lauf fertig gebacken. */
        DONE,
        /** Aus einem früheren Lauf übernommen (Manifest und SHA-256 geprüft). */
        RESUMED
    }

    /**
     * Beschreibung eines Atlas.
     *
     * @param name Dateiname ohne Endung ({@code [A-Za-z0-9_-]+})
     * @param surfaces Szene des Atlas
     * @param texelsPerSide Texel je Seite und gebackener Fläche
     * @param samples Ziel-Samples je Texel
     */
    public record AtlasSpec(String name, List<PathTracedLightmapBaker.Surface> surfaces, int texelsPerSide,
                            int samples) {

        /** Prüft Name und Größen. */
        public AtlasSpec {
            Objects.requireNonNull(name, "name");
            if (!name.matches("[A-Za-z0-9_-]+")) {
                throw new IllegalArgumentException("Ungültiger Atlasname: " + name);
            }
            surfaces = List.copyOf(surfaces);
            if (texelsPerSide <= 0 || samples <= 0) {
                throw new IllegalArgumentException("texelsPerSide und samples müssen > 0 sein");
            }
        }
    }

    /** Manifest-Eintrag eines fertigen Atlas. */
    private record ManifestEntry(String fingerprint, String sha256) {
    }

    private final Path outputDir;
    private final List<AtlasSpec> atlases;
    private final int batchSamples;
    private final long seed;
    private final Object lock = new Object();
    private final AtlasState[] atlasStates;
    private final int[] atlasSamples;
    private final List<Consumer<GiBakeJob>> listeners = new CopyOnWriteArrayList<>();
    private final AtomicInteger bakedAtlases = new AtomicInteger();
    private volatile State state = State.IDLE;
    private volatile boolean pauseRequested;
    private volatile boolean cancelRequested;
    private volatile Throwable failure;
    private Thread thread;

    /**
     * Erzeugt einen Job.
     *
     * @param outputDir Ausgabeverzeichnis (wird angelegt)
     * @param atlases Atlanten in Backreihenfolge
     * @param batchSamples Samples je Block zwischen zwei Pause-/Abbruch-Prüfungen
     * @param seed Zufallsstartwert (Atlas {@code i} verwendet {@code seed + i})
     */
    public GiBakeJob(Path outputDir, List<AtlasSpec> atlases, int batchSamples, long seed) {
        this.outputDir = Objects.requireNonNull(outputDir, "outputDir");
        this.atlases = List.copyOf(atlases);
        if (this.atlases.isEmpty() || batchSamples <= 0) {
            throw new IllegalArgumentException("Atlanten und batchSamples müssen vorhanden/positiv sein");
        }
        this.batchSamples = batchSamples;
        this.seed = seed;
        this.atlasStates = new AtlasState[this.atlases.size()];
        this.atlasSamples = new int[this.atlases.size()];
        Arrays.fill(atlasStates, AtlasState.PENDING);
    }

    /**
     * Registriert einen Beobachter, der nach jedem Sample-Block und jedem Zustandswechsel auf dem Job-Thread
     * aufgerufen wird.
     *
     * @param listener Beobachter
     */
    public void addListener(Consumer<GiBakeJob> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Startet den Job im Hintergrund.
     *
     * @throws IllegalStateException wenn der Job bereits gestartet wurde
     */
    public void start() {
        synchronized (lock) {
            if (state != State.IDLE) {
                throw new IllegalStateException("Job wurde bereits gestartet: " + state);
            }
            state = State.RUNNING;
            thread = new Thread(this::run, "gi-bake");
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** Hält den Job vor dem nächsten Sample-Block an. */
    public void pause() {
        boolean changed = false;
        synchronized (lock) {
            if (state == State.RUNNING) {
                pauseRequested = true;
                state = State.PAUSED;
                changed = true;
            }
        }
        if (changed) {
            fire();
        }
    }

    /** Setzt einen pausierten Job fort. */
    public void resume() {
        boolean changed = false;
        synchronized (lock) {
            if (state == State.PAUSED) {
                pauseRequested = false;
                state = State.RUNNING;
                lock.notifyAll();
                changed = true;
            }
        }
        if (changed) {
            fire();
        }
    }

    /** Bricht den Job ab; halbfertige Dateien werden gelöscht, fertige Atlanten bleiben. */
    public void cancel() {
        synchronized (lock) {
            if (state == State.RUNNING || state == State.PAUSED) {
                cancelRequested = true;
                pauseRequested = false;
                lock.notifyAll();
            }
        }
    }

    /**
     * Wartet auf das Ende des Jobs.
     *
     * @param timeoutMillis längste Wartezeit
     * @return Endzustand (oder aktueller Zustand bei Zeitüberschreitung)
     * @throws InterruptedException bei Unterbrechung
     */
    public State await(long timeoutMillis) throws InterruptedException {
        Thread t = thread;
        if (t != null) {
            t.join(timeoutMillis);
        }
        return state;
    }

    /**
     * Liefert den Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Liefert den Fehler eines gescheiterten Jobs.
     *
     * @return Fehler oder {@code null}
     */
    public Throwable failure() {
        return failure;
    }

    /**
     * Liefert die Atlanten.
     *
     * @return Beschreibungen
     */
    public List<AtlasSpec> atlases() {
        return atlases;
    }

    /**
     * Liefert den Zustand eines Atlas.
     *
     * @param index Atlas
     * @return Zustand
     */
    public synchronized AtlasState atlasState(int index) {
        return atlasStates[index];
    }

    /**
     * Liefert den Fortschritt eines Atlas.
     *
     * @param index Atlas
     * @return Anteil {@code 0..1}
     */
    public synchronized double atlasProgress(int index) {
        if (atlasStates[index] == AtlasState.DONE || atlasStates[index] == AtlasState.RESUMED) {
            return 1.0;
        }
        return Math.min(1.0, atlasSamples[index] / (double) atlases.get(index).samples());
    }

    /**
     * Liefert den Gesamtfortschritt.
     *
     * @return Mittel der Atlas-Fortschritte
     */
    public double overallProgress() {
        double sum = 0;
        for (int i = 0; i < atlases.size(); i++) {
            sum += atlasProgress(i);
        }
        return sum / atlases.size();
    }

    /**
     * Zählt die in diesem Lauf tatsächlich gebackenen Atlanten (ohne übernommene).
     *
     * @return gebackene Atlanten
     */
    public int bakedAtlasCount() {
        return bakedAtlases.get();
    }

    /**
     * Liefert den Pfad der fertigen KTX2-Datei eines Atlas.
     *
     * @param index Atlas
     * @return Pfad
     */
    public Path outputFile(int index) {
        return outputDir.resolve(atlases.get(index).name() + ".ktx2");
    }

    private void run() {
        try {
            Files.createDirectories(outputDir);
            deleteStaleParts();
            Map<String, ManifestEntry> manifest = readManifest();
            for (int i = 0; i < atlases.size(); i++) {
                if (cancelRequested) {
                    break;
                }
                AtlasSpec spec = atlases.get(i);
                String fingerprint = fingerprint(spec, seed + i, batchSamples);
                ManifestEntry known = manifest.get(spec.name());
                if (known != null && known.fingerprint().equals(fingerprint) && fileMatches(i, known.sha256())) {
                    setAtlas(i, AtlasState.RESUMED, spec.samples());
                    continue;
                }
                manifest.remove(spec.name());
                if (!bakeAtlas(i, spec, fingerprint, manifest)) {
                    break;
                }
            }
            finish(cancelRequested ? State.CANCELLED : State.COMPLETED);
        } catch (IOException | RuntimeException | NoSuchAlgorithmException e) {
            failure = e;
            deleteStaleParts0();
            finish(State.FAILED);
        }
    }

    private boolean bakeAtlas(int index, AtlasSpec spec, String fingerprint, Map<String, ManifestEntry> manifest)
            throws IOException, NoSuchAlgorithmException {
        setAtlas(index, AtlasState.BAKING, 0);
        PathTracedLightmapBaker baker = new PathTracedLightmapBaker(spec.surfaces(), spec.texelsPerSide(), true, 6, 1,
                seed + index);
        int done = 0;
        while (done < spec.samples()) {
            if (!waitIfPaused()) {
                setAtlas(index, AtlasState.PENDING, 0);
                return false;
            }
            int batch = Math.min(batchSamples, spec.samples() - done);
            baker.accumulate(batch);
            done += batch;
            setAtlas(index, AtlasState.BAKING, done);
        }
        if (cancelRequested) {
            setAtlas(index, AtlasState.PENDING, 0);
            return false;
        }
        byte[] ktx = encodeKtx2(baker);
        Path part = outputDir.resolve(spec.name() + ".ktx2.part");
        Path target = outputFile(index);
        Files.write(part, ktx);
        if (cancelRequested) {
            Files.deleteIfExists(part);
            setAtlas(index, AtlasState.PENDING, 0);
            return false;
        }
        Files.move(part, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        manifest.put(spec.name(), new ManifestEntry(fingerprint, sha256(ktx)));
        writeManifest(manifest);
        bakedAtlases.incrementAndGet();
        setAtlas(index, AtlasState.DONE, spec.samples());
        return true;
    }

    /** Wartet während einer Pause; liefert {@code false}, wenn abgebrochen wurde. */
    private boolean waitIfPaused() {
        synchronized (lock) {
            while (pauseRequested && !cancelRequested) {
                try {
                    lock.wait(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    cancelRequested = true;
                }
            }
            return !cancelRequested;
        }
    }

    private void setAtlas(int index, AtlasState atlasState, int samples) {
        synchronized (this) {
            atlasStates[index] = atlasState;
            atlasSamples[index] = samples;
        }
        fire();
    }

    private void finish(State end) {
        synchronized (lock) {
            state = end;
        }
        fire();
    }

    private void fire() {
        for (Consumer<GiBakeJob> l : listeners) {
            l.accept(this);
        }
    }

    private static byte[] encodeKtx2(PathTracedLightmapBaker baker) {
        float[] rgb = baker.image();
        int pixels = baker.atlasWidth() * baker.atlasHeight();
        ByteBuffer data = ByteBuffer.allocate(pixels * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (int p = 0; p < pixels; p++) {
            data.putShort(Float.floatToFloat16(rgb[p * 3]));
            data.putShort(Float.floatToFloat16(rgb[p * 3 + 1]));
            data.putShort(Float.floatToFloat16(rgb[p * 3 + 2]));
            data.putShort(Float.floatToFloat16(1.0f));
        }
        return CompressedTextureLoader.writeKtx2(VK_FORMAT_R16G16B16A16_SFLOAT, baker.atlasWidth(),
                baker.atlasHeight(), List.of(data.array()));
    }

    private boolean fileMatches(int index, String sha256) {
        try {
            Path file = outputFile(index);
            if (!Files.isRegularFile(file)) {
                return false;
            }
            byte[] bytes = Files.readAllBytes(file);
            CompressedTextureLoader.readKtx2(bytes);
            return sha256(bytes).equals(sha256);
        } catch (IOException | IllegalArgumentException | NoSuchAlgorithmException e) {
            return false;
        }
    }

    private Map<String, ManifestEntry> readManifest() {
        Path file = outputDir.resolve(MANIFEST);
        Map<String, ManifestEntry> result = new TreeMap<>();
        if (!Files.isRegularFile(file)) {
            return result;
        }
        try {
            JsonObject root = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                result.put(e.getKey(), new ManifestEntry(o.get("fingerprint").getAsString(),
                        o.get("sha256").getAsString()));
            }
        } catch (IOException | RuntimeException e) {
            result.clear();
        }
        return result;
    }

    private void writeManifest(Map<String, ManifestEntry> manifest) throws IOException {
        Path part = outputDir.resolve(MANIFEST + ".part");
        Files.writeString(part, GSON.toJson(manifest), StandardCharsets.UTF_8);
        Files.move(part, outputDir.resolve(MANIFEST), StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
    }

    private void deleteStaleParts() throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(outputDir, "*.part")) {
            for (Path p : stream) {
                Files.deleteIfExists(p);
            }
        }
    }

    private void deleteStaleParts0() {
        try {
            deleteStaleParts();
        } catch (IOException e) {
            // beim Aufräumen nach einem Fehler nichts weiter zu tun
        }
    }

    private static String fingerprint(AtlasSpec spec, long seed, int batch) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update((spec.name() + "|" + spec.texelsPerSide() + "|" + spec.samples() + "|" + seed + "|" + batch)
                .getBytes(StandardCharsets.UTF_8));
        List<Double> values = new ArrayList<>();
        for (PathTracedLightmapBaker.Surface s : spec.surfaces()) {
            digest.update(s.name().getBytes(StandardCharsets.UTF_8));
            for (double[] array : new double[][] {s.origin(), s.edgeU(), s.edgeV(), s.albedo(), s.emission(),
                s.normal()}) {
                for (double v : array) {
                    values.add(v);
                }
            }
            values.add(s.baked() ? 1.0 : 0.0);
        }
        ByteBuffer b = ByteBuffer.allocate(values.size() * 8);
        for (double v : values) {
            b.putDouble(v);
        }
        digest.update(b.array());
        return HexFormat.of().formatHex(digest.digest());
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
