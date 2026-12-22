package de.swfdtf.lsp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Persistenter Symbol- und Referenzindex eines Arbeitsbereichs. Je Quelldatei werden Deklarationen, Verweise und
 * Bezeichner-Häufigkeiten zusammen mit dem SHA-256 des Inhalts auf Platte gehalten. Beim Start wird nur der Hash jeder
 * Datei verglichen; unveränderte Dateien übernehmen ihren Eintrag, geänderte werden neu tokenisiert und gelöschte
 * Dateien fallen heraus. Die Indexdatei wird atomar ersetzt; ist sie beschädigt, wird vollständig neu aufgebaut.
 *
 * <p>Pfade im Index sind relativ zur Wurzel des Arbeitsbereichs und mit {@code /} getrennt.
 */
final class IndexPersistence {

    /** Kennung am Dateianfang ({@code KIDX}). */
    private static final int MAGIC = 0x4B494458;

    /** Version des Dateiformats; abweichende Versionen werden verworfen. */
    static final int FORMAT_VERSION = 1;

    private static final String SOURCE_SUFFIX = ".vjava";
    private static final int MAX_STRING_BYTES = 1 << 20;
    private static final int MAX_COUNT = 1 << 24;
    private static final int HASH_BYTES = 32;

    /**
     * Deklaration mit relativem Pfad.
     *
     * @param path Pfad der Datei relativ zur Arbeitsbereichswurzel
     * @param decl Deklaration
     */
    record Site(String path, FileTokenIndex.Decl decl) {
    }

    /**
     * Verweis mit relativem Pfad.
     *
     * @param path Pfad der Datei relativ zur Arbeitsbereichswurzel
     * @param ref  Verweis
     */
    record RefSite(String path, FileTokenIndex.Ref ref) {
    }

    /**
     * Ergebnis eines Abgleichs.
     *
     * @param reused   Dateien, deren Eintrag unverändert übernommen wurde
     * @param reparsed Dateien, die neu tokenisiert wurden (neu oder geändert)
     * @param removed  Einträge gelöschter Dateien
     */
    record Refresh(int reused, int reparsed, int removed) {
    }

    /**
     * Indexeintrag einer Datei.
     *
     * @param hash         SHA-256 des Inhalts
     * @param decls        Deklarationen
     * @param refs         Verweise
     * @param identCounts  Häufigkeit je Bezeichner
     */
    private record Entry(byte[] hash, List<FileTokenIndex.Decl> decls, List<FileTokenIndex.Ref> refs,
                         Map<String, Integer> identCounts) {
    }

    private final Path indexFile;
    private final Map<String, Entry> entries = new TreeMap<>();
    private final Map<String, List<Site>> declsByName = new HashMap<>();
    private final Map<String, List<RefSite>> refsByName = new HashMap<>();
    private boolean persisted;

    private IndexPersistence(Path indexFile) {
        this.indexFile = indexFile;
    }

    /**
     * Öffnet den Index aus seiner Datei. Fehlt die Datei oder ist sie beschädigt, beginnt der Index leer.
     *
     * @param indexFile Pfad der Indexdatei
     * @return geöffneter Index
     */
    static IndexPersistence open(Path indexFile) {
        IndexPersistence index = new IndexPersistence(indexFile);
        if (Files.isRegularFile(indexFile)) {
            try {
                index.read();
                index.persisted = true;
            } catch (IOException e) {
                index.entries.clear();
            }
        }
        return index;
    }

    /**
     * Gleicht den Index mit allen {@code .vjava}-Dateien unterhalb der Wurzel ab und speichert ihn bei Änderungen.
     *
     * @param root Wurzel des Arbeitsbereichs
     * @return Anzahl wiederverwendeter, neu tokenisierter und entfernter Einträge
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    Refresh refresh(Path root) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Map<String, Entry> next = new TreeMap<>();
        int reused = 0;
        int reparsed = 0;
        for (Path file : sourceFiles(base)) {
            byte[] bytes = Files.readAllBytes(file);
            String key = base.relativize(file).toString().replace('\\', '/');
            byte[] hash = sha256(bytes);
            Entry old = entries.get(key);
            if (old != null && Arrays.equals(old.hash(), hash)) {
                next.put(key, old);
                reused++;
            } else {
                next.put(key, entryOf(hash, new FileTokenIndex(new String(bytes, StandardCharsets.UTF_8))));
                reparsed++;
            }
        }
        int removed = 0;
        for (String key : entries.keySet()) {
            if (!next.containsKey(key)) {
                removed++;
            }
        }
        entries.clear();
        entries.putAll(next);
        rebuildLookups();
        if (!persisted || reparsed > 0 || removed > 0) {
            save();
            persisted = true;
        }
        return new Refresh(reused, reparsed, removed);
    }

    /**
     * Liefert den Ort der Indexdatei eines Arbeitsbereichs: {@code <Basis>/<SHA-256(Wurzel)>.kidx}. Eine zentrale
     * Basis hält die Projektordner frei von Indexdateien.
     *
     * @param baseDir Basisverzeichnis aller Indexdateien
     * @param root    Wurzel des Arbeitsbereichs
     * @return Pfad der Indexdatei
     */
    static Path indexFileFor(Path baseDir, Path root) {
        String key = root.toAbsolutePath().normalize().toString();
        StringBuilder hex = new StringBuilder();
        for (byte b : sha256(key.getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format(Locale.ROOT, "%02x", b));
        }
        return baseDir.resolve(hex.substring(0, 32) + ".kidx");
    }

    /**
     * Stellt für jede Datei, deren Text weiterhin zum gespeicherten Hash passt, einen {@link FileTokenIndex} ohne
     * Tokenisierung her.
     *
     * @param root   Wurzel des Arbeitsbereichs (wie bei {@link #refresh(Path)})
     * @param textOf liefert den aktuellen Text zu einer Datei-URI oder {@code null}
     * @param sink   nimmt URI und wiederhergestellten Index entgegen
     */
    void restoreInto(Path root, Function<String, String> textOf, BiConsumer<String, FileTokenIndex> sink) {
        Path base = root.toAbsolutePath().normalize();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            String uri = base.resolve(e.getKey()).toUri().toString();
            String text = textOf.apply(uri);
            if (text != null && Arrays.equals(e.getValue().hash(), sha256(text.getBytes(StandardCharsets.UTF_8)))) {
                Entry v = e.getValue();
                sink.accept(uri, FileTokenIndex.restored(text, v.decls(), v.refs(), v.identCounts()));
            }
        }
    }

    /**
     * Liefert alle Deklarationen eines Namens im Arbeitsbereich.
     *
     * @param name Name
     * @return Fundorte, sortiert nach Pfad
     */
    List<Site> declarations(String name) {
        return declsByName.getOrDefault(name, Collections.emptyList());
    }

    /**
     * Liefert alle Verweise auf einen Namen im Arbeitsbereich.
     *
     * @param name Name
     * @return Fundorte, sortiert nach Pfad
     */
    List<RefSite> references(String name) {
        return refsByName.getOrDefault(name, Collections.emptyList());
    }

    /**
     * Liefert die Anzahl indizierter Dateien.
     *
     * @return Anzahl der Einträge
     */
    int size() {
        return entries.size();
    }

    private static List<Path> sourceFiles(Path base) throws IOException {
        if (!Files.isDirectory(base)) {
            return Collections.emptyList();
        }
        try (Stream<Path> walk = Files.walk(base)) {
            return walk.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(SOURCE_SUFFIX))
                    .filter(p -> !isHidden(base.relativize(p)))
                    .sorted()
                    .toList();
        }
    }

    private static boolean isHidden(Path relative) {
        for (Path part : relative) {
            if (part.toString().startsWith(".")) {
                return true;
            }
        }
        return false;
    }

    private static Entry entryOf(byte[] hash, FileTokenIndex idx) {
        return new Entry(hash, idx.decls(), idx.refs(), idx.identCounts());
    }

    private void rebuildLookups() {
        declsByName.clear();
        refsByName.clear();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            for (FileTokenIndex.Decl d : e.getValue().decls()) {
                declsByName.computeIfAbsent(d.name(), k -> new ArrayList<>()).add(new Site(e.getKey(), d));
            }
            for (FileTokenIndex.Ref r : e.getValue().refs()) {
                refsByName.computeIfAbsent(r.name(), k -> new ArrayList<>()).add(new RefSite(e.getKey(), r));
            }
        }
    }

    private void save() throws IOException {
        Path parent = indexFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = indexFile.resolveSibling(indexFile.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeInt(entries.size());
            for (Map.Entry<String, Entry> e : entries.entrySet()) {
                writeEntry(out, e.getKey(), e.getValue());
            }
        }
        Files.move(tmp, indexFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void writeEntry(DataOutputStream out, String key, Entry v) throws IOException {
        writeString(out, key);
        out.write(v.hash());
        out.writeInt(v.decls().size());
        for (FileTokenIndex.Decl d : v.decls()) {
            writeString(out, d.name());
            writeString(out, d.kind());
            writeString(out, d.detail());
            out.writeInt(d.start());
            out.writeInt(d.line());
            out.writeInt(d.column());
            out.writeInt(d.length());
        }
        out.writeInt(v.refs().size());
        for (FileTokenIndex.Ref r : v.refs()) {
            writeString(out, r.name());
            writeString(out, r.role());
            out.writeInt(r.start());
            out.writeInt(r.line());
            out.writeInt(r.column());
            out.writeInt(r.length());
        }
        out.writeInt(v.identCounts().size());
        for (Map.Entry<String, Integer> c : v.identCounts().entrySet()) {
            writeString(out, c.getKey());
            out.writeInt(c.getValue());
        }
    }

    private void read() throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(indexFile)))) {
            if (in.readInt() != MAGIC || in.readInt() != FORMAT_VERSION) {
                throw new IOException("Indexdatei hat fremde Kennung oder Version");
            }
            int count = readCount(in);
            for (int i = 0; i < count; i++) {
                String key = readString(in);
                byte[] hash = new byte[HASH_BYTES];
                in.readFully(hash);
                entries.put(key, readEntry(in, hash));
            }
        }
        rebuildLookups();
    }

    private static Entry readEntry(DataInputStream in, byte[] hash) throws IOException {
        int declCount = readCount(in);
        List<FileTokenIndex.Decl> decls = new ArrayList<>(declCount);
        for (int i = 0; i < declCount; i++) {
            decls.add(new FileTokenIndex.Decl(readString(in), readString(in), readString(in),
                    in.readInt(), in.readInt(), in.readInt(), in.readInt()));
        }
        int refCount = readCount(in);
        List<FileTokenIndex.Ref> refs = new ArrayList<>(refCount);
        for (int i = 0; i < refCount; i++) {
            refs.add(new FileTokenIndex.Ref(readString(in), readString(in),
                    in.readInt(), in.readInt(), in.readInt(), in.readInt()));
        }
        int identCount = readCount(in);
        Map<String, Integer> idents = new HashMap<>();
        for (int i = 0; i < identCount; i++) {
            idents.put(readString(in), in.readInt());
        }
        return new Entry(hash, decls, refs, idents);
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > MAX_STRING_BYTES) {
            throw new IOException("Ungültige Zeichenkettenlänge im Index: " + length);
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static int readCount(DataInputStream in) throws IOException {
        int count = in.readInt();
        if (count < 0 || count > MAX_COUNT) {
            throw new IOException("Ungültige Anzahl im Index: " + count);
        }
        return count;
    }

    private static byte[] sha256(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 ist in jeder Java-21-Laufzeit verfügbar", e);
        }
    }
}
