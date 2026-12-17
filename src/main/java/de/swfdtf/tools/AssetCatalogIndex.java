package de.swfdtf.tools;

import de.swfdtf.assets.DurableKvStore;
import de.swfdtf.parser.VJavaLexer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Persistenter Asset-Katalog-Index mit inkrementellem Hash-Scanner ({@code #1227}).
 *
 * <p>Speichert je Datei unter {@code assets/} Größe, Änderungszeit, SHA-256, Tags, Bildabmessungen (PNG),
 * Audio-Dauer (WAV) und die Skript-Referenzen ({@code datei.vjava:zeile}) in einer lokalen binären Datenbank
 * {@code .kagayaki/asset-catalog.db} ({@link DurableKvStore}: CRC32C-gesichertes Append-Log, atomare
 * Transaktionen). Ein Scan durchläuft den Projektbaum parallel (Fork-Join je Verzeichnis) nur mit
 * Datei-Attributen; gehasht und analysiert
 * werden ausschließlich Dateien, deren Größe oder Änderungszeit sich geändert hat, und Skripte werden nur bei
 * Änderung neu tokenisiert ({@link VJavaLexer}). Alle Änderungen eines Scans landen in einer Transaktion.
 * {@link #scanInBackground(Executor)} führt den Delta-Scan asynchron aus.</p>
 *
 * <p>Referenzen werden aus String-Literalen der {@code LINE}-/{@code JAVA_BLOCK}-Tokens gewonnen, die einen
 * Asset-Pfad (relativ zum Projekt oder zu {@code assets/}) benennen.</p>
 */
public final class AssetCatalogIndex implements AutoCloseable {

    /** Relativer Pfad der Katalog-Datenbank im Projekt. */
    public static final String DATABASE_PATH = ".kagayaki/asset-catalog.db";

    private static final String ASSET_PREFIX = "a:";
    private static final String SCRIPT_PREFIX = "s:";
    private static final int RECORD_VERSION = 1;
    private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern PATH_LIKE = Pattern.compile("[^\\s\"]+\\.[A-Za-z0-9]{1,8}");
    private static final Set<String> SKIPPED_DIRS = Set.of(".git", ".kagayaki", ".gradle", "build", "node_modules");

    /**
     * Katalogeintrag eines Assets.
     *
     * @param path            Projektpfad mit {@code /}, z. B. {@code assets/bg/park.png}
     * @param size            Größe in Byte
     * @param modifiedNanos   Änderungszeit in Nanosekunden seit 1970
     * @param sha256          SHA-256 (hex)
     * @param mediaType       Medientyp
     * @param tags            Tags (sortiert)
     * @param width           Bildbreite oder {@code -1}
     * @param height          Bildhöhe oder {@code -1}
     * @param durationSeconds Audio-Dauer oder {@code -1}
     * @param references      referenzierende Skriptstellen {@code datei.vjava:zeile} (sortiert)
     */
    public record AssetRecord(String path, long size, long modifiedNanos, String sha256,
                              AssetMetadataInspector.MediaType mediaType, Set<String> tags, int width, int height,
                              double durationSeconds, Set<String> references) {

        /**
         * Kopiert die Mengen sortiert und unveränderlich.
         */
        public AssetRecord {
            tags = Collections.unmodifiableSet(new TreeSet<>(tags));
            references = Collections.unmodifiableSet(new TreeSet<>(references));
        }

        AssetRecord withReferences(Set<String> refs) {
            return new AssetRecord(path, size, modifiedNanos, sha256, mediaType, tags, width, height,
                    durationSeconds, refs);
        }
    }

    /**
     * Ergebnis eines Scans.
     *
     * @param assetsScanned   gesehene Asset-Dateien
     * @param added           neu aufgenommene Assets
     * @param modified        inhaltlich geänderte Assets
     * @param removed         entfernte Assets
     * @param hashed          tatsächlich gehashte Dateien
     * @param scriptsReparsed neu tokenisierte Skripte
     * @param changedPaths    hinzugefügte, geänderte oder entfernte Asset-Pfade (sortiert)
     * @param elapsedNanos    Laufzeit in Nanosekunden
     */
    public record ScanReport(int assetsScanned, int added, int modified, int removed, int hashed,
                             int scriptsReparsed, List<String> changedPaths, long elapsedNanos) {

        /**
         * Kopiert die Pfadliste unveränderlich.
         */
        public ScanReport {
            changedPaths = List.copyOf(changedPaths);
        }
    }

    private record ScriptRecord(long size, long modifiedNanos, List<String> refs) {
    }

    private record FileStat(long size, long modifiedNanos) {
    }

    private final Path projectRoot;
    private final DurableKvStore store;
    private final AssetMetadataInspector inspector = new AssetMetadataInspector();
    private final Map<String, AssetRecord> assets = new HashMap<>();
    private final Map<String, ScriptRecord> scripts = new HashMap<>();

    private AssetCatalogIndex(Path projectRoot, DurableKvStore store) {
        this.projectRoot = projectRoot;
        this.store = store;
    }

    /**
     * Öffnet (oder erzeugt) den Katalog eines Projekts und lädt den gespeicherten Stand.
     *
     * @param projectRoot Projektwurzel
     * @return Katalog
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public static AssetCatalogIndex open(Path projectRoot) throws IOException {
        Path root = projectRoot.toAbsolutePath().normalize();
        AssetCatalogIndex index = new AssetCatalogIndex(root, DurableKvStore.open(root.resolve(DATABASE_PATH)));
        for (String key : index.store.keys()) {
            byte[] value = index.store.get(key).orElseThrow();
            if (key.startsWith(ASSET_PREFIX)) {
                index.assets.put(key.substring(ASSET_PREFIX.length()), decodeAsset(key.substring(2), value));
            } else if (key.startsWith(SCRIPT_PREFIX)) {
                index.scripts.put(key.substring(SCRIPT_PREFIX.length()), decodeScript(value));
            }
        }
        return index;
    }

    /**
     * Führt einen inkrementellen Delta-Scan aus.
     *
     * @return Scan-Bericht
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public synchronized ScanReport scan() throws IOException {
        long t0 = System.nanoTime();
        Map<String, FileStat> assetFiles = new HashMap<>(assets.size() * 2 + 16);
        Map<String, FileStat> scriptFiles = new HashMap<>();
        walk(assetFiles, scriptFiles);

        DurableKvStore.Transaction tx = store.begin();
        List<String> changed = new ArrayList<>();
        int added = 0;
        int modified = 0;
        int hashed = 0;
        Set<String> addedPaths = new TreeSet<>();
        Set<String> touchedAssets = new TreeSet<>();
        for (Map.Entry<String, FileStat> e : assetFiles.entrySet()) {
            String path = e.getKey();
            FileStat st = e.getValue();
            AssetRecord old = assets.get(path);
            if (old != null && old.size() == st.size() && old.modifiedNanos() == st.modifiedNanos()) {
                continue;
            }
            String sha = sha256(projectRoot.resolve(path));
            hashed++;
            AssetRecord rec;
            if (old != null && old.sha256().equals(sha)) {
                rec = new AssetRecord(path, st.size(), st.modifiedNanos(), sha, old.mediaType(), old.tags(),
                        old.width(), old.height(), old.durationSeconds(), old.references());
            } else {
                rec = analyze(path, st, sha, old);
                changed.add(path);
                if (old == null) {
                    added++;
                    addedPaths.add(path);
                } else {
                    modified++;
                }
            }
            assets.put(path, rec);
            touchedAssets.add(path);
        }
        List<String> removedPaths = new ArrayList<>();
        for (String path : assets.keySet()) {
            if (!assetFiles.containsKey(path)) {
                removedPaths.add(path);
            }
        }
        for (String path : removedPaths) {
            assets.remove(path);
            tx.delete(ASSET_PREFIX + path);
            changed.add(path);
        }

        int reparsed = 0;
        Map<String, Set<String>> refDelta = new HashMap<>();
        for (Map.Entry<String, FileStat> e : scriptFiles.entrySet()) {
            ScriptRecord old = scripts.get(e.getKey());
            if (old != null && old.size() == e.getValue().size()
                    && old.modifiedNanos() == e.getValue().modifiedNanos()) {
                continue;
            }
            ScriptRecord rec = new ScriptRecord(e.getValue().size(), e.getValue().modifiedNanos(),
                    extractReferences(e.getKey()));
            reparsed++;
            scripts.put(e.getKey(), rec);
            tx.put(SCRIPT_PREFIX + e.getKey(), encodeScript(rec));
            markRefs(old, refDelta);
            markRefs(rec, refDelta);
        }
        List<String> removedScripts = new ArrayList<>();
        for (String s : scripts.keySet()) {
            if (!scriptFiles.containsKey(s)) {
                removedScripts.add(s);
            }
        }
        for (String s : removedScripts) {
            markRefs(scripts.remove(s), refDelta);
            tx.delete(SCRIPT_PREFIX + s);
        }
        Set<String> refTargets = new TreeSet<>(refDelta.keySet());
        refTargets.addAll(addedPaths);
        if (!refTargets.isEmpty()) {
            Map<String, Set<String>> refs = currentReferences(refTargets);
            for (String target : refTargets) {
                AssetRecord rec = assets.get(target);
                if (rec != null) {
                    Set<String> now = refs.getOrDefault(target, Set.of());
                    if (!now.equals(rec.references())) {
                        assets.put(target, rec.withReferences(now));
                        touchedAssets.add(target);
                    }
                }
            }
        }
        for (String path : touchedAssets) {
            tx.put(ASSET_PREFIX + path, encodeAsset(assets.get(path)));
        }
        if (tx.size() > 0) {
            tx.commit();
        } else {
            tx.rollback();
        }
        Collections.sort(changed);
        return new ScanReport(assetFiles.size(), added, modified, removedPaths.size(), hashed, reparsed, changed,
                System.nanoTime() - t0);
    }

    /**
     * Führt {@link #scan()} asynchron aus.
     *
     * @param executor Hintergrund-Executor
     * @return Future des Berichts
     */
    public CompletableFuture<ScanReport> scanInBackground(Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return scan();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, executor);
    }

    /**
     * Liefert einen Eintrag.
     *
     * @param path Projektpfad, z. B. {@code assets/bg/park.png}
     * @return Eintrag oder leer
     */
    public synchronized Optional<AssetRecord> get(String path) {
        return Optional.ofNullable(assets.get(path));
    }

    /**
     * Liefert alle Einträge sortiert nach Pfad.
     *
     * @return Einträge
     */
    public synchronized List<AssetRecord> all() {
        return new ArrayList<>(new TreeMap<>(assets).values());
    }

    /**
     * Liefert die Zahl der Einträge.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return assets.size();
    }

    /**
     * Setzt die Tags eines Assets (persistent).
     *
     * @param path Projektpfad
     * @param tags Tags
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void setTags(String path, Set<String> tags) throws IOException {
        AssetRecord rec = assets.get(path);
        if (rec == null) {
            throw new IllegalArgumentException("Unbekanntes Asset " + path);
        }
        AssetRecord updated = new AssetRecord(rec.path(), rec.size(), rec.modifiedNanos(), rec.sha256(),
                rec.mediaType(), tags, rec.width(), rec.height(), rec.durationSeconds(), rec.references());
        assets.put(path, updated);
        store.begin().put(ASSET_PREFIX + path, encodeAsset(updated)).commit();
    }

    /**
     * Setzt die Tags vieler Assets in einer einzigen Transaktion ({@code #1243}).
     *
     * @param tagsByPath Projektpfad zu Tags; hierarchische Tags trennen Ebenen mit {@code /}
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void setTags(Map<String, Set<String>> tagsByPath) throws IOException {
        DurableKvStore.Transaction tx = store.begin();
        Map<String, AssetRecord> updated = new HashMap<>();
        for (Map.Entry<String, Set<String>> e : tagsByPath.entrySet()) {
            AssetRecord rec = assets.get(e.getKey());
            if (rec == null) {
                throw new IllegalArgumentException("Unbekanntes Asset " + e.getKey());
            }
            AssetRecord next = new AssetRecord(rec.path(), rec.size(), rec.modifiedNanos(), rec.sha256(),
                    rec.mediaType(), e.getValue(), rec.width(), rec.height(), rec.durationSeconds(), rec.references());
            updated.put(e.getKey(), next);
            tx.put(ASSET_PREFIX + e.getKey(), encodeAsset(next));
        }
        tx.commit();
        assets.putAll(updated);
    }

    /**
     * Sucht Assets mit einem Tag.
     *
     * @param tag Tag
     * @return Einträge sortiert nach Pfad
     */
    public synchronized List<AssetRecord> findByTag(String tag) {
        return all().stream().filter(r -> r.tags().contains(tag)).toList();
    }

    /**
     * Sucht Assets ohne Skript-Referenz.
     *
     * @return Einträge sortiert nach Pfad
     */
    public synchronized List<AssetRecord> unreferenced() {
        return all().stream().filter(r -> r.references().isEmpty()).toList();
    }

    @Override
    public synchronized void close() throws IOException {
        store.close();
    }

    private void walk(Map<String, FileStat> assetFiles, Map<String, FileStat> scriptFiles) {
        ConcurrentHashMap<String, FileStat> found = new ConcurrentHashMap<>(assets.size() * 2 + 64);
        ConcurrentHashMap<String, FileStat> foundScripts = new ConcurrentHashMap<>();
        ForkJoinPool.commonPool().invoke(new DirectoryTask(projectRoot, "", found, foundScripts));
        assetFiles.putAll(found);
        scriptFiles.putAll(foundScripts);
    }

    /** Paralleler Verzeichnisdurchlauf: je Verzeichnis eine Fork-Join-Aufgabe, Attribute per {@code lstat}. */
    private static final class DirectoryTask extends RecursiveAction {
        private static final long serialVersionUID = 1L;
        private final transient Path dir;
        private final String rel;
        private final transient Map<String, FileStat> assetFiles;
        private final transient Map<String, FileStat> scriptFiles;

        DirectoryTask(Path dir, String rel, Map<String, FileStat> assetFiles, Map<String, FileStat> scriptFiles) {
            this.dir = dir;
            this.rel = rel;
            this.assetFiles = assetFiles;
            this.scriptFiles = scriptFiles;
        }

        @Override
        protected void compute() {
            List<DirectoryTask> subdirs = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path child : stream) {
                    String name = child.getFileName().toString();
                    BasicFileAttributes attrs;
                    try {
                        attrs = Files.readAttributes(child, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                    } catch (IOException e) {
                        continue;
                    }
                    String childRel = rel + name;
                    if (attrs.isDirectory()) {
                        if (!SKIPPED_DIRS.contains(name)) {
                            subdirs.add(new DirectoryTask(child, childRel + "/", assetFiles, scriptFiles));
                        }
                    } else if (attrs.isRegularFile()) {
                        FileStat st = new FileStat(attrs.size(), nanos(attrs));
                        if (childRel.startsWith("assets/")) {
                            if (!childRel.endsWith(".vmeta")) {
                                assetFiles.put(childRel, st);
                            }
                        } else if (childRel.endsWith(".vjava")) {
                            scriptFiles.put(childRel, st);
                        }
                    }
                }
            } catch (IOException e) {
                return;
            }
            invokeAll(subdirs);
        }
    }

    private static long nanos(BasicFileAttributes attrs) {
        Instant t = attrs.lastModifiedTime().toInstant();
        return t.getEpochSecond() * 1_000_000_000L + t.getNano();
    }

    private AssetRecord analyze(String path, FileStat st, String sha, AssetRecord old) throws IOException {
        AssetMetadataInspector.MediaType type = AssetMetadataInspector.MediaType.OTHER;
        int w = -1;
        int h = -1;
        double dur = -1;
        Optional<AssetMetadataInspector.AssetMetadata> meta = inspector.inspectAsset(projectRoot, path);
        if (meta.isPresent()) {
            type = meta.get().mediaType();
            w = meta.get().widthPx().orElse(-1);
            h = meta.get().heightPx().orElse(-1);
            dur = meta.get().durationSeconds().orElse(-1.0);
        }
        return new AssetRecord(path, st.size(), st.modifiedNanos(), sha, type,
                old == null ? Set.of() : old.tags(), w, h, dur, old == null ? Set.of() : old.references());
    }

    private List<String> extractReferences(String scriptPath) throws IOException {
        String source = Files.readString(projectRoot.resolve(scriptPath), StandardCharsets.UTF_8);
        List<String[]> lines = new ArrayList<>();
        try {
            for (VJavaLexer.Token t : VJavaLexer.tokenize(source, scriptPath)) {
                if (t.type() == VJavaLexer.TokenType.LINE) {
                    lines.add(new String[] {String.valueOf(t.lineNumber()), t.text()});
                } else if (t.type() == VJavaLexer.TokenType.JAVA_BLOCK) {
                    lines.add(new String[] {String.valueOf(t.lineNumber()), t.text() + "\n" + t.code()});
                }
            }
        } catch (RuntimeException e) {
            String[] raw = source.split("\n", -1);
            for (int i = 0; i < raw.length; i++) {
                lines.add(new String[] {String.valueOf(i + 1), raw[i]});
            }
        }
        List<String> refs = new ArrayList<>();
        for (String[] line : lines) {
            Matcher m = STRING_LITERAL.matcher(line[1]);
            while (m.find()) {
                String candidate = m.group(1).replace('\\', '/');
                while (candidate.startsWith("./")) {
                    candidate = candidate.substring(2);
                }
                if (PATH_LIKE.matcher(candidate).matches()) {
                    refs.add((candidate.startsWith("assets/") ? candidate : "assets/" + candidate)
                            + "\u0000" + scriptPath + ":" + line[0]);
                }
            }
        }
        return refs;
    }

    private static void markRefs(ScriptRecord rec, Map<String, Set<String>> delta) {
        if (rec == null) {
            return;
        }
        for (String r : rec.refs()) {
            delta.computeIfAbsent(r.substring(0, r.indexOf('\u0000')), k -> new TreeSet<>());
        }
    }

    private Map<String, Set<String>> currentReferences(Set<String> targets) {
        Map<String, Set<String>> out = new HashMap<>();
        for (ScriptRecord s : scripts.values()) {
            for (String r : s.refs()) {
                int sep = r.indexOf('\u0000');
                String target = r.substring(0, sep);
                if (targets.contains(target)) {
                    out.computeIfAbsent(target, k -> new TreeSet<>()).add(r.substring(sep + 1));
                }
            }
        }
        return out;
    }

    private static String sha256(Path file) throws IOException {
        MessageDigest md;
        try {
            md = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        byte[] buf = new byte[64 * 1024];
        try (InputStream in = Files.newInputStream(file)) {
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static byte[] encodeAsset(AssetRecord r) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(128);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(RECORD_VERSION);
            out.writeLong(r.size());
            out.writeLong(r.modifiedNanos());
            out.write(HexFormat.of().parseHex(r.sha256()));
            out.writeByte(r.mediaType().ordinal());
            out.writeInt(r.width());
            out.writeInt(r.height());
            out.writeDouble(r.durationSeconds());
            writeStrings(out, r.tags());
            writeStrings(out, r.references());
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static AssetRecord decodeAsset(String path, byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        int version = in.readUnsignedByte();
        if (version != RECORD_VERSION) {
            throw new IOException("Unbekannte Katalog-Version " + version);
        }
        long size = in.readLong();
        long mtime = in.readLong();
        byte[] sha = new byte[32];
        in.readFully(sha);
        AssetMetadataInspector.MediaType type = AssetMetadataInspector.MediaType.values()[in.readUnsignedByte()];
        int w = in.readInt();
        int h = in.readInt();
        double dur = in.readDouble();
        Set<String> tags = new TreeSet<>(readStrings(in));
        Set<String> refs = new TreeSet<>(readStrings(in));
        return new AssetRecord(path, size, mtime, HexFormat.of().formatHex(sha), type, tags, w, h, dur, refs);
    }

    private static byte[] encodeScript(ScriptRecord r) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(RECORD_VERSION);
            out.writeLong(r.size());
            out.writeLong(r.modifiedNanos());
            writeStrings(out, r.refs());
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ScriptRecord decodeScript(byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        if (in.readUnsignedByte() != RECORD_VERSION) {
            throw new IOException("Unbekannte Katalog-Version");
        }
        long size = in.readLong();
        long mtime = in.readLong();
        return new ScriptRecord(size, mtime, List.copyOf(readStrings(in)));
    }

    private static void writeStrings(DataOutputStream out, Collection<String> values) throws IOException {
        out.writeInt(values.size());
        for (String v : values) {
            byte[] b = v.getBytes(StandardCharsets.UTF_8);
            out.writeInt(b.length);
            out.write(b);
        }
    }

    private static List<String> readStrings(DataInputStream in) throws IOException {
        int n = in.readInt();
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            byte[] b = new byte[in.readInt()];
            in.readFully(b);
            out.add(new String(b, StandardCharsets.UTF_8));
        }
        return out;
    }
}
