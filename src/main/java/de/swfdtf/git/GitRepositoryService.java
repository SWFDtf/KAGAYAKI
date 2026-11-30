package de.swfdtf.git;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermission;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Nativer Pure-Java-Git-Kern ({@code #1226}) ohne Abhängigkeit zur externen {@code git}-CLI.
 *
 * <p>Unterstützt Repository-Erkennung (inkl. {@code .git}-Datei mit {@code gitdir:}), SHA-1- und SHA-256-
 * Objektformate, lose Objekte und Pack-Dateien (Index v2, {@code OFS_DELTA}/{@code REF_DELTA}), lose und
 * gepackte Refs, Index-Dateien (DIRC v2/v3), {@code stage}, Baum-Erzeugung aus dem Index, {@code commit},
 * {@code checkout}, Baum-/Blob-Diffing sowie 3-Wege-Merge (diff3) samt Merge-Commit.</p>
 *
 * <p>Nicht unterstützt: Index v4 (Pfadkompression), Sparse-Index, Submodule-Inhalte, Alternates,
 * Pack-Schreiben, Hooks. Die Instanz ist nicht thread-sicher.</p>
 */
public final class GitRepositoryService {

    /** Dateimodus regulärer Dateien. */
    public static final int MODE_FILE = 0100644;
    /** Dateimodus ausführbarer Dateien. */
    public static final int MODE_EXECUTABLE = 0100755;
    /** Dateimodus symbolischer Links. */
    public static final int MODE_SYMLINK = 0120000;
    /** Dateimodus von Unterbäumen. */
    public static final int MODE_TREE = 040000;
    /** Dateimodus von Gitlinks (Submodulen). */
    public static final int MODE_GITLINK = 0160000;

    private static final Pattern SHA256_FORMAT =
            Pattern.compile("(?im)^\\s*objectformat\\s*=\\s*sha256\\s*$");
    private static final HexFormat HEX = HexFormat.of();

    /** Hash-Algorithmus des Objektformats. */
    public enum HashAlgorithm {
        /** Klassisches SHA-1-Objektformat (20 Byte). */
        SHA1("SHA-1", 20),
        /** SHA-256-Objektformat (32 Byte, {@code extensions.objectFormat = sha256}). */
        SHA256("SHA-256", 32);

        private final String jcaName;
        private final int length;

        HashAlgorithm(String jcaName, int length) {
            this.jcaName = jcaName;
            this.length = length;
        }

        /**
         * Liefert die Hash-Länge in Byte.
         *
         * @return Länge in Byte
         */
        public int length() {
            return length;
        }

        /**
         * Erzeugt einen neuen Message-Digest dieses Algorithmus.
         *
         * @return Digest
         */
        public MessageDigest newDigest() {
            try {
                return MessageDigest.getInstance(jcaName);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(jcaName + " nicht verfügbar", e);
            }
        }
    }

    /** Git-Objekttyp mit Pack-Typcode. */
    public enum ObjectType {
        /** Commit-Objekt. */
        COMMIT(1, "commit"),
        /** Baum-Objekt. */
        TREE(2, "tree"),
        /** Blob-Objekt. */
        BLOB(3, "blob"),
        /** Annotiertes Tag. */
        TAG(4, "tag");

        private final int code;
        private final String label;

        ObjectType(int code, String label) {
            this.code = code;
            this.label = label;
        }

        /**
         * Liefert den Typnamen im Objektkopf.
         *
         * @return z. B. {@code "blob"}
         */
        public String label() {
            return label;
        }

        static ObjectType ofCode(int code) {
            for (ObjectType t : values()) {
                if (t.code == code) {
                    return t;
                }
            }
            throw new IllegalArgumentException("Unbekannter Pack-Objekttyp " + code);
        }

        static ObjectType ofLabel(String label) {
            for (ObjectType t : values()) {
                if (t.label.equals(label)) {
                    return t;
                }
            }
            throw new IllegalArgumentException("Unbekannter Objekttyp " + label);
        }
    }

    /**
     * Ein dekodiertes Git-Objekt.
     *
     * @param type Objekttyp
     * @param data Rohinhalt ohne Kopf
     */
    public record GitObject(ObjectType type, byte[] data) {
    }

    /**
     * Ein Eintrag eines Baum-Objekts.
     *
     * @param mode Dateimodus (z. B. {@link #MODE_FILE})
     * @param name Name ohne Pfad
     * @param id   hexadezimale Objekt-ID
     */
    public record TreeEntry(int mode, String name, String id) {

        /**
         * Prüft, ob der Eintrag einen Unterbaum bezeichnet.
         *
         * @return {@code true} für Bäume
         */
        public boolean isTree() {
            return mode == MODE_TREE;
        }
    }

    /**
     * Ein Eintrag der Index-Datei ({@code .git/index}).
     *
     * @param path      Pfad relativ zum Arbeitsbaum (mit {@code /})
     * @param mode      Dateimodus
     * @param id        hexadezimale Blob-ID
     * @param stage     Merge-Stufe (0 = normal)
     * @param ctimeSec  ctime Sekunden
     * @param ctimeNano ctime Nanosekunden
     * @param mtimeSec  mtime Sekunden
     * @param mtimeNano mtime Nanosekunden
     * @param dev       Gerätenummer (32 Bit)
     * @param ino       Inode (32 Bit)
     * @param uid       Benutzer-ID
     * @param gid       Gruppen-ID
     * @param size      Dateigröße (32 Bit)
     */
    public record IndexEntry(String path, int mode, String id, int stage, int ctimeSec, int ctimeNano,
                             int mtimeSec, int mtimeNano, int dev, int ino, int uid, int gid, int size) {
    }

    /**
     * Autor-/Committer-Identität mit Zeitstempel.
     *
     * @param name            Name
     * @param email           E-Mail
     * @param epochSeconds    Sekunden seit 1970
     * @param tzOffsetMinutes Zeitzonen-Versatz in Minuten
     */
    public record PersonIdent(String name, String email, long epochSeconds, int tzOffsetMinutes) {

        /**
         * Formatiert die Identität wie im Commit-Objekt.
         *
         * @return z. B. {@code "Ann <a@b> 1700000000 +0100"}
         */
        public String format() {
            int abs = Math.abs(tzOffsetMinutes);
            return String.format(Locale.ROOT, "%s <%s> %d %c%02d%02d", name, email, epochSeconds,
                    tzOffsetMinutes < 0 ? '-' : '+', abs / 60, abs % 60);
        }

        static PersonIdent parse(String s) {
            int lt = s.indexOf('<');
            int gt = s.indexOf('>', lt);
            String name = s.substring(0, Math.max(0, lt - 1));
            String email = s.substring(lt + 1, gt);
            String[] rest = s.substring(gt + 1).trim().split(" ");
            long epoch = Long.parseLong(rest[0]);
            int tz = 0;
            if (rest.length > 1 && rest[1].length() == 5) {
                int hh = Integer.parseInt(rest[1].substring(1, 3));
                int mm = Integer.parseInt(rest[1].substring(3, 5));
                tz = (hh * 60 + mm) * (rest[1].charAt(0) == '-' ? -1 : 1);
            }
            return new PersonIdent(name, email, epoch, tz);
        }
    }

    /**
     * Dekodierter Commit.
     *
     * @param id        Commit-ID
     * @param tree      Baum-ID
     * @param parents   Eltern-IDs
     * @param author    Autor
     * @param committer Committer
     * @param message   Nachricht
     */
    public record CommitInfo(String id, String tree, List<String> parents, PersonIdent author,
                             PersonIdent committer, String message) {
    }

    /** Art einer Baum-Änderung. */
    public enum ChangeType {
        /** Pfad neu. */
        ADDED,
        /** Pfad entfernt. */
        DELETED,
        /** Inhalt oder Modus geändert. */
        MODIFIED
    }

    /**
     * Eine Änderung zwischen zwei Bäumen (rekursiv, nur Blätter).
     *
     * @param type    Änderungsart
     * @param path    Pfad
     * @param oldMode alter Modus (0 falls neu)
     * @param newMode neuer Modus (0 falls entfernt)
     * @param oldId   alte ID ({@code null} falls neu)
     * @param newId   neue ID ({@code null} falls entfernt)
     */
    public record TreeChange(ChangeType type, String path, int oldMode, int newMode, String oldId, String newId) {
    }

    /**
     * Ergebnis eines 3-Wege-Baum-Merges.
     *
     * @param treeId    ID des zusammengeführten Baums (Konfliktdateien mit Markern)
     * @param conflicts Pfade mit Konflikten (sortiert)
     */
    public record MergeOutcome(String treeId, List<String> conflicts) {

        /**
         * Kopiert die Konfliktliste unveränderlich.
         */
        public MergeOutcome {
            conflicts = List.copyOf(conflicts);
        }

        /**
         * Prüft, ob der Merge konfliktfrei ist.
         *
         * @return {@code true} ohne Konflikte
         */
        public boolean clean() {
            return conflicts.isEmpty();
        }
    }

    private record FileState(int mode, String id) {
    }

    private record PackIndex(Path packFile, byte[] hashes, int count, long[] offsets) {
    }

    private final Path workTree;
    private final Path gitDir;
    private final HashAlgorithm algorithm;
    private List<PackIndex> packs;
    private final Map<Path, MappedByteBuffer> packMaps = new HashMap<>();

    private GitRepositoryService(Path workTree, Path gitDir, HashAlgorithm algorithm) {
        this.workTree = workTree;
        this.gitDir = gitDir;
        this.algorithm = algorithm;
    }

    /**
     * Öffnet ein bestehendes Repository mit Arbeitsbaum {@code workTree} und Git-Verzeichnis {@code gitDir}.
     *
     * @param workTree Arbeitsbaum
     * @param gitDir   Git-Verzeichnis
     * @return Dienst
     * @throws IOException bei Lesefehlern der Konfiguration
     */
    public static GitRepositoryService open(Path workTree, Path gitDir) throws IOException {
        Path config = gitDir.resolve("config");
        HashAlgorithm alg = HashAlgorithm.SHA1;
        if (Files.isRegularFile(config)
                && SHA256_FORMAT.matcher(Files.readString(config, StandardCharsets.UTF_8)).find()) {
            alg = HashAlgorithm.SHA256;
        }
        return new GitRepositoryService(workTree.toAbsolutePath().normalize(),
                gitDir.toAbsolutePath().normalize(), alg);
    }

    /**
     * Sucht ausgehend von {@code start} aufwärts nach einem Repository ({@code .git}-Verzeichnis oder
     * {@code .git}-Datei mit {@code gitdir:}-Verweis auf ein vollständiges Git-Verzeichnis, z. B. bei Submodulen;
     * Linked-Worktrees mit {@code commondir} werden nicht unterstützt).
     *
     * @param start Startverzeichnis oder -datei
     * @return Dienst oder leer, falls kein Repository gefunden wurde
     * @throws IOException bei Lesefehlern
     */
    public static Optional<GitRepositoryService> discover(Path start) throws IOException {
        Path dir = start.toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            dir = dir.getParent();
        }
        while (dir != null) {
            Path dotGit = dir.resolve(".git");
            if (Files.isDirectory(dotGit) && Files.isDirectory(dotGit.resolve("objects"))) {
                return Optional.of(open(dir, dotGit));
            }
            if (Files.isRegularFile(dotGit)) {
                String content = Files.readString(dotGit, StandardCharsets.UTF_8).trim();
                if (content.startsWith("gitdir:")) {
                    Path target = dir.resolve(content.substring(7).trim()).normalize();
                    return Optional.of(open(dir, target));
                }
            }
            dir = dir.getParent();
        }
        return Optional.empty();
    }

    /**
     * Legt ein neues, leeres Repository mit Branch {@code main} an.
     *
     * @param workTree  Arbeitsbaum
     * @param algorithm Objektformat
     * @return Dienst
     * @throws IOException bei Schreibfehlern
     */
    public static GitRepositoryService init(Path workTree, HashAlgorithm algorithm) throws IOException {
        Path gitDir = workTree.resolve(".git");
        Files.createDirectories(gitDir.resolve("objects/pack"));
        Files.createDirectories(gitDir.resolve("objects/info"));
        Files.createDirectories(gitDir.resolve("refs/heads"));
        Files.createDirectories(gitDir.resolve("refs/tags"));
        Files.writeString(gitDir.resolve("HEAD"), "ref: refs/heads/main\n", StandardCharsets.UTF_8);
        StringBuilder config = new StringBuilder("[core]\n");
        config.append("\trepositoryformatversion = ").append(algorithm == HashAlgorithm.SHA256 ? 1 : 0).append('\n');
        config.append("\tfilemode = true\n\tbare = false\n\tlogallrefupdates = true\n");
        if (algorithm == HashAlgorithm.SHA256) {
            config.append("[extensions]\n\tobjectformat = sha256\n");
        }
        Files.writeString(gitDir.resolve("config"), config.toString(), StandardCharsets.UTF_8);
        return open(workTree, gitDir);
    }

    /**
     * Liefert den Arbeitsbaum.
     *
     * @return Arbeitsbaum
     */
    public Path workTree() {
        return workTree;
    }

    /**
     * Liefert das Git-Verzeichnis.
     *
     * @return Git-Verzeichnis
     */
    public Path gitDir() {
        return gitDir;
    }

    /**
     * Liefert das Objektformat.
     *
     * @return Hash-Algorithmus
     */
    public HashAlgorithm hashAlgorithm() {
        return algorithm;
    }

    // ------------------------------------------------------------------ Objekte

    /**
     * Berechnet die Objekt-ID von {@code data} ohne zu schreiben (wie {@code git hash-object}).
     *
     * @param type Objekttyp
     * @param data Inhalt
     * @return hexadezimale ID
     */
    public String hashObject(ObjectType type, byte[] data) {
        MessageDigest md = algorithm.newDigest();
        md.update(header(type, data.length));
        md.update(data);
        return HEX.formatHex(md.digest());
    }

    /**
     * Schreibt ein Objekt als loses, zlib-komprimiertes Objekt (idempotent).
     *
     * @param type Objekttyp
     * @param data Inhalt
     * @return hexadezimale ID
     * @throws IOException bei Schreibfehlern
     */
    public String writeObject(ObjectType type, byte[] data) throws IOException {
        String id = hashObject(type, data);
        Path target = looseObjectPath(id);
        if (Files.exists(target) || findInPacks(id) != null) {
            return id;
        }
        Files.createDirectories(target.getParent());
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION);
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length / 2 + 64);
        byte[] head = header(type, data.length);
        byte[] full = new byte[head.length + data.length];
        System.arraycopy(head, 0, full, 0, head.length);
        System.arraycopy(data, 0, full, head.length, data.length);
        deflater.setInput(full);
        deflater.finish();
        byte[] buf = new byte[8192];
        while (!deflater.finished()) {
            int n = deflater.deflate(buf);
            out.write(buf, 0, n);
        }
        deflater.end();
        Path tmp = Files.createTempFile(target.getParent(), "tmp_obj_", ".tmp");
        Files.write(tmp, out.toByteArray());
        try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (FileAlreadyExistsException e) {
            Files.deleteIfExists(tmp);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return id;
    }

    /**
     * Prüft, ob ein Objekt lose oder gepackt vorhanden ist.
     *
     * @param id hexadezimale ID
     * @return {@code true}, falls vorhanden
     * @throws IOException bei Lesefehlern
     */
    public boolean hasObject(String id) throws IOException {
        return Files.exists(looseObjectPath(id)) || findInPacks(id) != null;
    }

    /**
     * Liest ein Objekt (lose oder aus Pack-Dateien, Deltas werden aufgelöst).
     *
     * @param id hexadezimale ID
     * @return Objekt
     * @throws IOException bei Lese-/Formatfehlern oder fehlendem Objekt
     */
    public GitObject readObject(String id) throws IOException {
        Path loose = looseObjectPath(id);
        if (Files.exists(loose)) {
            byte[] raw = inflateAll(Files.readAllBytes(loose));
            int sp = indexOf(raw, (byte) ' ', 0);
            int nul = indexOf(raw, (byte) 0, sp);
            ObjectType type = ObjectType.ofLabel(new String(raw, 0, sp, StandardCharsets.US_ASCII));
            int size = Integer.parseInt(new String(raw, sp + 1, nul - sp - 1, StandardCharsets.US_ASCII));
            return new GitObject(type, Arrays.copyOfRange(raw, nul + 1, nul + 1 + size));
        }
        Object[] hit = findInPacks(id);
        if (hit == null) {
            throw new IOException("Objekt nicht gefunden: " + id);
        }
        return readPacked((PackIndex) hit[0], (Long) hit[1]);
    }

    /**
     * Liest einen Baum.
     *
     * @param id Baum-ID
     * @return Einträge in gespeicherter Reihenfolge
     * @throws IOException bei Fehlern
     */
    public List<TreeEntry> readTree(String id) throws IOException {
        GitObject obj = readObject(id);
        if (obj.type() != ObjectType.TREE) {
            throw new IOException(id + " ist kein Baum, sondern " + obj.type());
        }
        byte[] d = obj.data();
        List<TreeEntry> entries = new ArrayList<>();
        int p = 0;
        int hl = algorithm.length();
        while (p < d.length) {
            int sp = indexOf(d, (byte) ' ', p);
            int nul = indexOf(d, (byte) 0, sp);
            int mode = Integer.parseInt(new String(d, p, sp - p, StandardCharsets.US_ASCII), 8);
            String name = new String(d, sp + 1, nul - sp - 1, StandardCharsets.UTF_8);
            String eid = HEX.formatHex(d, nul + 1, nul + 1 + hl);
            entries.add(new TreeEntry(mode, name, eid));
            p = nul + 1 + hl;
        }
        return entries;
    }

    /**
     * Serialisiert und schreibt einen Baum; die Einträge werden git-konform sortiert
     * (Verzeichnisse wie {@code name + "/"}).
     *
     * @param entries Einträge
     * @return Baum-ID
     * @throws IOException bei Schreibfehlern
     */
    public String writeTree(List<TreeEntry> entries) throws IOException {
        return writeObject(ObjectType.TREE, encodeTree(entries));
    }

    /**
     * Serialisiert einen Baum git-konform (sortiert) ohne zu schreiben.
     *
     * @param entries Einträge
     * @return Bytes des Baum-Objekts
     */
    public byte[] encodeTree(List<TreeEntry> entries) {
        List<TreeEntry> sorted = new ArrayList<>(entries);
        sorted.sort(GitRepositoryService::compareTreeEntries);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (TreeEntry e : sorted) {
            out.writeBytes(Integer.toOctalString(e.mode()).getBytes(StandardCharsets.US_ASCII));
            out.write(' ');
            out.writeBytes(e.name().getBytes(StandardCharsets.UTF_8));
            out.write(0);
            out.writeBytes(HEX.parseHex(e.id()));
        }
        return out.toByteArray();
    }

    /**
     * Liest einen Commit.
     *
     * @param id Commit-ID
     * @return dekodierter Commit
     * @throws IOException bei Fehlern
     */
    public CommitInfo readCommit(String id) throws IOException {
        GitObject obj = readObject(id);
        if (obj.type() != ObjectType.COMMIT) {
            throw new IOException(id + " ist kein Commit");
        }
        String text = new String(obj.data(), StandardCharsets.UTF_8);
        int split = text.indexOf("\n\n");
        String headerText = split < 0 ? text : text.substring(0, split);
        String message = split < 0 ? "" : text.substring(split + 2);
        String tree = null;
        List<String> parents = new ArrayList<>();
        PersonIdent author = null;
        PersonIdent committer = null;
        for (String line : headerText.split("\n")) {
            if (line.startsWith("tree ")) {
                tree = line.substring(5);
            } else if (line.startsWith("parent ")) {
                parents.add(line.substring(7));
            } else if (line.startsWith("author ")) {
                author = PersonIdent.parse(line.substring(7));
            } else if (line.startsWith("committer ")) {
                committer = PersonIdent.parse(line.substring(10));
            }
        }
        return new CommitInfo(id, tree, List.copyOf(parents), author, committer, message);
    }

    /**
     * Schreibt ein Commit-Objekt (ohne Ref-Aktualisierung). Die Nachricht erhält wie bei
     * {@code git commit-tree -m} ein abschließendes {@code '\n'}, falls es fehlt.
     *
     * @param tree      Baum-ID
     * @param parents   Eltern-IDs
     * @param author    Autor
     * @param committer Committer
     * @param message   Nachricht
     * @return Commit-ID
     * @throws IOException bei Schreibfehlern
     */
    public String writeCommit(String tree, List<String> parents, PersonIdent author, PersonIdent committer,
                              String message) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("tree ").append(tree).append('\n');
        for (String p : parents) {
            sb.append("parent ").append(p).append('\n');
        }
        sb.append("author ").append(author.format()).append('\n');
        sb.append("committer ").append(committer.format()).append('\n');
        sb.append('\n').append(message);
        if (!message.endsWith("\n")) {
            sb.append('\n');
        }
        return writeObject(ObjectType.COMMIT, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ Refs

    /**
     * Löst eine Revision auf: {@code HEAD}, Branch-/Tag-Name, voller Ref-Name oder volle Objekt-ID.
     *
     * @param rev Revision
     * @return Objekt-ID oder leer (z. B. ungeborener Branch)
     * @throws IOException bei Lesefehlern
     */
    public Optional<String> resolve(String rev) throws IOException {
        if (rev.length() == algorithm.length() * 2 && rev.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
            return Optional.of(rev.toLowerCase(Locale.ROOT));
        }
        if ("HEAD".equals(rev)) {
            return resolveRef("HEAD", 0);
        }
        for (String candidate : List.of(rev, "refs/heads/" + rev, "refs/tags/" + rev)) {
            Optional<String> id = resolveRef(candidate, 0);
            if (id.isPresent()) {
                return id;
            }
        }
        return Optional.empty();
    }

    /**
     * Liefert den aktuellen Branch-Namen (ohne {@code refs/heads/}) oder leer bei abgelöstem HEAD.
     *
     * @return Branch
     * @throws IOException bei Lesefehlern
     */
    public Optional<String> currentBranch() throws IOException {
        String head = Files.readString(gitDir.resolve("HEAD"), StandardCharsets.UTF_8).trim();
        if (head.startsWith("ref: refs/heads/")) {
            return Optional.of(head.substring("ref: refs/heads/".length()));
        }
        return Optional.empty();
    }

    /**
     * Setzt einen Ref (lose Ref-Datei) auf eine Objekt-ID.
     *
     * @param refName voller Ref-Name, z. B. {@code refs/heads/main}
     * @param id      Objekt-ID
     * @throws IOException bei Schreibfehlern
     */
    public void updateRef(String refName, String id) throws IOException {
        Path ref = gitDir.resolve(refName);
        Files.createDirectories(ref.getParent());
        writeAtomically(ref, (id + "\n").getBytes(StandardCharsets.US_ASCII));
    }

    private Optional<String> resolveRef(String name, int depth) throws IOException {
        if (depth > 10) {
            throw new IOException("Ref-Zyklus bei " + name);
        }
        Path file = gitDir.resolve(name);
        if (Files.isRegularFile(file)) {
            String content = Files.readString(file, StandardCharsets.UTF_8).trim();
            if (content.startsWith("ref: ")) {
                return resolveRef(content.substring(5).trim(), depth + 1);
            }
            return content.isEmpty() ? Optional.empty() : Optional.of(content);
        }
        Path packed = gitDir.resolve("packed-refs");
        if (Files.isRegularFile(packed)) {
            for (String line : Files.readAllLines(packed, StandardCharsets.UTF_8)) {
                if (line.startsWith("#") || line.startsWith("^") || line.isBlank()) {
                    continue;
                }
                int sp = line.indexOf(' ');
                if (sp > 0 && line.substring(sp + 1).equals(name)) {
                    return Optional.of(line.substring(0, sp));
                }
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ Index

    /**
     * Liest die Index-Datei (Version 2 oder 3; Erweiterungen werden übersprungen).
     *
     * @return Einträge (leer, falls kein Index existiert)
     * @throws IOException bei Lese-/Formatfehlern oder ungültiger Prüfsumme
     */
    public List<IndexEntry> readIndex() throws IOException {
        Path index = gitDir.resolve("index");
        if (!Files.isRegularFile(index)) {
            return List.of();
        }
        byte[] d = Files.readAllBytes(index);
        int hl = algorithm.length();
        MessageDigest md = algorithm.newDigest();
        md.update(d, 0, d.length - hl);
        if (!Arrays.equals(md.digest(), Arrays.copyOfRange(d, d.length - hl, d.length))) {
            throw new IOException("Index-Prüfsumme ungültig");
        }
        ByteBuffer bb = ByteBuffer.wrap(d);
        if (bb.getInt() != 0x44495243) {
            throw new IOException("Kein DIRC-Index");
        }
        int version = bb.getInt();
        if (version != 2 && version != 3) {
            throw new IOException("Index-Version " + version + " nicht unterstützt");
        }
        int count = bb.getInt();
        List<IndexEntry> entries = new ArrayList<>(count);
        for (int n = 0; n < count; n++) {
            int start = bb.position();
            int ctS = bb.getInt();
            int ctN = bb.getInt();
            int mtS = bb.getInt();
            int mtN = bb.getInt();
            int dev = bb.getInt();
            int ino = bb.getInt();
            int mode = bb.getInt();
            int uid = bb.getInt();
            int gid = bb.getInt();
            int size = bb.getInt();
            byte[] hash = new byte[hl];
            bb.get(hash);
            int flags = bb.getShort() & 0xFFFF;
            if (version == 3 && (flags & 0x4000) != 0) {
                bb.getShort();
            }
            int nameStart = bb.position();
            int nul = indexOf(d, (byte) 0, nameStart);
            String path = new String(d, nameStart, nul - nameStart, StandardCharsets.UTF_8);
            int entryLen = nul - start;
            int padded = (entryLen + 8) & ~7;
            bb.position(start + padded);
            entries.add(new IndexEntry(path, mode, HEX.formatHex(hash), (flags >> 12) & 3,
                    ctS, ctN, mtS, mtN, dev, ino, uid, gid, size));
        }
        return entries;
    }

    /**
     * Schreibt die Index-Datei (Version 2, ohne Erweiterungen) atomar; Einträge werden nach Pfad-Bytes sortiert.
     *
     * @param entries Einträge
     * @throws IOException bei Schreibfehlern
     */
    public void writeIndex(List<IndexEntry> entries) throws IOException {
        List<IndexEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparing((IndexEntry e) -> e.path().getBytes(StandardCharsets.UTF_8),
                Arrays::compareUnsigned).thenComparingInt(IndexEntry::stage));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteBuffer head = ByteBuffer.allocate(12);
        head.putInt(0x44495243).putInt(2).putInt(sorted.size());
        out.writeBytes(head.array());
        int hl = algorithm.length();
        for (IndexEntry e : sorted) {
            byte[] name = e.path().getBytes(StandardCharsets.UTF_8);
            int fixed = 40 + hl + 2;
            int len = (fixed + name.length + 8) & ~7;
            ByteBuffer bb = ByteBuffer.allocate(len);
            bb.putInt(e.ctimeSec()).putInt(e.ctimeNano()).putInt(e.mtimeSec()).putInt(e.mtimeNano())
                    .putInt(e.dev()).putInt(e.ino()).putInt(e.mode()).putInt(e.uid()).putInt(e.gid())
                    .putInt(e.size());
            bb.put(HEX.parseHex(e.id()));
            bb.putShort((short) ((e.stage() << 12) | Math.min(name.length, 0xFFF)));
            bb.put(name);
            out.writeBytes(bb.array());
        }
        MessageDigest md = algorithm.newDigest();
        byte[] body = out.toByteArray();
        md.update(body);
        out.writeBytes(md.digest());
        writeAtomically(gitDir.resolve("index"), out.toByteArray());
    }

    /**
     * Übernimmt Pfade des Arbeitsbaums in den Index ({@code git add}); fehlende Dateien werden aus dem Index
     * entfernt ({@code git add -A}-Semantik für die angegebenen Pfade). Verzeichnisse werden rekursiv erfasst
     * ({@code .git} ausgenommen).
     *
     * @param paths Pfade relativ zum Arbeitsbaum (leer = gesamter Arbeitsbaum)
     * @throws IOException bei Lese-/Schreibfehlern
     */
    public void stage(List<String> paths) throws IOException {
        TreeMap<String, IndexEntry> index = new TreeMap<>();
        for (IndexEntry e : readIndex()) {
            if (e.stage() == 0) {
                index.put(e.path(), e);
            }
        }
        List<String> targets = paths.isEmpty() ? List.of("") : paths;
        for (String raw : targets) {
            String rel = normalizeRel(raw);
            Path abs = rel.isEmpty() ? workTree : workTree.resolve(rel);
            String prefix = rel.isEmpty() ? "" : rel + "/";
            index.keySet().removeIf(p -> (p.equals(rel) || p.startsWith(prefix))
                    && !Files.exists(workTree.resolve(p), LinkOption.NOFOLLOW_LINKS));
            if (Files.isDirectory(abs, LinkOption.NOFOLLOW_LINKS)) {
                for (String file : listWorkTreeFiles(abs)) {
                    index.put(file, stageFile(file));
                }
            } else if (Files.exists(abs, LinkOption.NOFOLLOW_LINKS)) {
                index.put(rel, stageFile(rel));
            }
        }
        writeIndex(new ArrayList<>(index.values()));
    }

    /**
     * Erzeugt aus dem Index (Stufe 0) rekursiv alle Baum-Objekte ({@code git write-tree}).
     *
     * @return ID des Wurzelbaums
     * @throws IOException bei Fehlern
     */
    public String writeTreeFromIndex() throws IOException {
        Map<String, FileState> files = new TreeMap<>();
        for (IndexEntry e : readIndex()) {
            if (e.stage() != 0) {
                throw new IOException("Index enthält ungelöste Konflikte: " + e.path());
            }
            files.put(e.path(), new FileState(e.mode(), e.id()));
        }
        return writeTreeFromFiles(files);
    }

    /**
     * Committet den aktuellen Index auf den aktuellen Branch (bzw. abgelösten HEAD).
     *
     * @param message   Nachricht
     * @param author    Autor
     * @param committer Committer
     * @return Commit-ID
     * @throws IOException bei Fehlern
     */
    public String commit(String message, PersonIdent author, PersonIdent committer) throws IOException {
        String tree = writeTreeFromIndex();
        List<String> parents = resolve("HEAD").map(List::of).orElse(List.of());
        String id = writeCommit(tree, parents, author, committer, message);
        moveHead(id);
        return id;
    }

    /**
     * Checkt eine Revision aus: Arbeitsbaum und Index werden auf den Zielbaum gesetzt, im alten Index
     * verfolgte, im Ziel fehlende Dateien gelöscht. Branch-Namen setzen HEAD symbolisch, IDs lösen HEAD ab.
     * Lokale, nicht committete Änderungen an verfolgten Dateien werden überschrieben.
     *
     * @param rev Branch-Name oder Commit-ID
     * @throws IOException bei Fehlern oder unbekannter Revision
     */
    public void checkout(String rev) throws IOException {
        String commitId = resolve(rev).orElseThrow(() -> new IOException("Unbekannte Revision " + rev));
        Map<String, FileState> target = flattenTree(readCommit(commitId).tree());
        writeWorkTreeAndIndex(target);
        boolean isBranch = Files.isRegularFile(gitDir.resolve("refs/heads/" + rev))
                || resolveRef("refs/heads/" + rev, 0).isPresent();
        String head = isBranch ? "ref: refs/heads/" + rev + "\n" : commitId + "\n";
        writeAtomically(gitDir.resolve("HEAD"), head.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ Diff & Merge

    /**
     * Rekursiver Baumvergleich ({@code git diff-tree -r}); {@code null} steht für den leeren Baum.
     *
     * @param oldTree alte Baum-ID oder {@code null}
     * @param newTree neue Baum-ID oder {@code null}
     * @return Änderungen sortiert nach Pfad
     * @throws IOException bei Lesefehlern
     */
    public List<TreeChange> diffTrees(String oldTree, String newTree) throws IOException {
        Map<String, FileState> a = oldTree == null ? Map.of() : flattenTree(oldTree);
        Map<String, FileState> b = newTree == null ? Map.of() : flattenTree(newTree);
        TreeSet<String> paths = new TreeSet<>(a.keySet());
        paths.addAll(b.keySet());
        List<TreeChange> changes = new ArrayList<>();
        for (String p : paths) {
            FileState x = a.get(p);
            FileState y = b.get(p);
            if (x == null) {
                changes.add(new TreeChange(ChangeType.ADDED, p, 0, y.mode(), null, y.id()));
            } else if (y == null) {
                changes.add(new TreeChange(ChangeType.DELETED, p, x.mode(), 0, x.id(), null));
            } else if (!x.equals(y)) {
                changes.add(new TreeChange(ChangeType.MODIFIED, p, x.mode(), y.mode(), x.id(), y.id()));
            }
        }
        return changes;
    }

    /**
     * Unified-Diff zweier Blobs ({@code null} = leer).
     *
     * @param oldBlob alte Blob-ID oder {@code null}
     * @param newBlob neue Blob-ID oder {@code null}
     * @return Unified-Diff-Hunks
     * @throws IOException bei Lesefehlern
     */
    public String diffBlobs(String oldBlob, String newBlob) throws IOException {
        byte[] a = oldBlob == null ? new byte[0] : readObject(oldBlob).data();
        byte[] b = newBlob == null ? new byte[0] : readObject(newBlob).data();
        return GitLineDiff.unified(GitLineDiff.splitLines(a), GitLineDiff.splitLines(b));
    }

    /**
     * Bestimmt die beste gemeinsame Vorfahren-Commit-ID (Merge-Basis).
     *
     * @param a Commit-ID
     * @param b Commit-ID
     * @return Merge-Basis oder leer bei unverbundener Historie
     * @throws IOException bei Lesefehlern
     */
    public Optional<String> mergeBase(String a, String b) throws IOException {
        Set<String> ancA = ancestors(a);
        Set<String> common = new LinkedHashSet<>();
        for (String c : ancestors(b)) {
            if (ancA.contains(c)) {
                common.add(c);
            }
        }
        Set<String> dominated = new TreeSet<>();
        for (String c : common) {
            for (String p : readCommit(c).parents()) {
                dominated.addAll(ancestors(p));
            }
        }
        return common.stream().filter(c -> !dominated.contains(c)).sorted().findFirst();
    }

    /**
     * 3-Wege-Merge dreier Bäume auf Dateiebene mit diff3 für beidseitig geänderte Text-Blobs.
     *
     * @param baseTree   Basis-Baum ({@code null} = leer)
     * @param oursTree   eigener Baum
     * @param theirsTree fremder Baum
     * @return zusammengeführter Baum und Konfliktpfade
     * @throws IOException bei Fehlern
     */
    public MergeOutcome mergeTrees(String baseTree, String oursTree, String theirsTree) throws IOException {
        Map<String, FileState> base = baseTree == null ? Map.of() : flattenTree(baseTree);
        Map<String, FileState> ours = flattenTree(oursTree);
        Map<String, FileState> theirs = flattenTree(theirsTree);
        TreeSet<String> paths = new TreeSet<>(base.keySet());
        paths.addAll(ours.keySet());
        paths.addAll(theirs.keySet());
        Map<String, FileState> result = new TreeMap<>();
        List<String> conflicts = new ArrayList<>();
        for (String p : paths) {
            FileState b = base.get(p);
            FileState o = ours.get(p);
            FileState t = theirs.get(p);
            FileState merged;
            if (Objects.equals(o, t)) {
                merged = o;
            } else if (Objects.equals(o, b)) {
                merged = t;
            } else if (Objects.equals(t, b)) {
                merged = o;
            } else if (o != null && t != null && o.mode() != MODE_GITLINK && t.mode() != MODE_GITLINK) {
                byte[] bd = b == null ? new byte[0] : readObject(b.id()).data();
                byte[] od = readObject(o.id()).data();
                byte[] td = readObject(t.id()).data();
                GitLineDiff.MergeText text = GitLineDiff.merge3(GitLineDiff.splitLines(bd),
                        GitLineDiff.splitLines(od), GitLineDiff.splitLines(td));
                int mode = b != null && o.mode() == b.mode() ? t.mode() : o.mode();
                if (text.conflicts() > 0 || isBinary(od) || isBinary(td)) {
                    conflicts.add(p);
                }
                merged = new FileState(mode, writeObject(ObjectType.BLOB, text.toBytes()));
            } else {
                conflicts.add(p);
                merged = o != null ? o : t;
            }
            if (merged != null) {
                result.put(p, merged);
            }
        }
        return new MergeOutcome(writeTreeFromFiles(result), conflicts);
    }

    /**
     * Führt {@code rev} in den aktuellen HEAD zusammen: Fast-Forward, falls möglich, sonst 3-Wege-Merge
     * mit Merge-Commit (zwei Eltern). Bei Konflikten wird nichts committet; Arbeitsbaum und Index bleiben
     * unverändert und das Ergebnis enthält die Konfliktpfade.
     *
     * @param rev       zu mergende Revision
     * @param message   Merge-Nachricht
     * @param author    Autor
     * @param committer Committer
     * @return Merge-Ergebnis (bei Erfolg ist HEAD aktualisiert und ausgecheckt)
     * @throws IOException bei Fehlern
     */
    public MergeOutcome merge(String rev, String message, PersonIdent author, PersonIdent committer)
            throws IOException {
        String ours = resolve("HEAD").orElseThrow(() -> new IOException("HEAD ist ungeboren"));
        String theirs = resolve(rev).orElseThrow(() -> new IOException("Unbekannte Revision " + rev));
        Optional<String> base = mergeBase(ours, theirs);
        if (base.isPresent() && base.get().equals(theirs)) {
            return new MergeOutcome(readCommit(ours).tree(), List.of());
        }
        String commitId;
        MergeOutcome outcome;
        if (base.isPresent() && base.get().equals(ours)) {
            commitId = theirs;
            outcome = new MergeOutcome(readCommit(theirs).tree(), List.of());
        } else {
            outcome = mergeTrees(base.map(this::treeOfUnchecked).orElse(null),
                    readCommit(ours).tree(), readCommit(theirs).tree());
            if (!outcome.clean()) {
                return outcome;
            }
            commitId = writeCommit(outcome.treeId(), List.of(ours, theirs), author, committer, message);
        }
        writeWorkTreeAndIndex(flattenTree(outcome.treeId()));
        moveHead(commitId);
        return outcome;
    }

    // ------------------------------------------------------------------ interne Helfer

    private String treeOfUnchecked(String commit) {
        try {
            return readCommit(commit).tree();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Set<String> ancestors(String start) throws IOException {
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            String c = queue.poll();
            if (seen.add(c)) {
                queue.addAll(readCommit(c).parents());
            }
        }
        return seen;
    }

    private void moveHead(String id) throws IOException {
        String head = Files.readString(gitDir.resolve("HEAD"), StandardCharsets.UTF_8).trim();
        if (head.startsWith("ref: ")) {
            updateRef(head.substring(5).trim(), id);
        } else {
            writeAtomically(gitDir.resolve("HEAD"), (id + "\n").getBytes(StandardCharsets.US_ASCII));
        }
    }

    private void writeWorkTreeAndIndex(Map<String, FileState> target) throws IOException {
        for (IndexEntry e : readIndex()) {
            if (!target.containsKey(e.path())) {
                Path file = workTree.resolve(e.path());
                Files.deleteIfExists(file);
                Path parent = file.getParent();
                while (parent != null && !parent.equals(workTree) && isEmptyDir(parent)) {
                    Files.delete(parent);
                    parent = parent.getParent();
                }
            }
        }
        List<IndexEntry> entries = new ArrayList<>();
        for (Map.Entry<String, FileState> en : target.entrySet()) {
            String path = en.getKey();
            FileState st = en.getValue();
            Path file = workTree.resolve(path);
            if (st.mode() == MODE_GITLINK) {
                Files.createDirectories(file);
                entries.add(new IndexEntry(path, st.mode(), st.id(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
                continue;
            }
            Files.createDirectories(file.getParent());
            byte[] data = readObject(st.id()).data();
            if (Files.isSymbolicLink(file) || Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                Files.delete(file);
            }
            if (st.mode() == MODE_SYMLINK) {
                Files.createSymbolicLink(file, Path.of(new String(data, StandardCharsets.UTF_8)));
            } else {
                Files.write(file, data);
                setExecutable(file, st.mode() == MODE_EXECUTABLE);
            }
            entries.add(statEntry(path, st.mode(), st.id(), file));
        }
        writeIndex(entries);
    }

    private static boolean isEmptyDir(Path dir) throws IOException {
        if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
            return !ds.iterator().hasNext();
        }
    }

    private static void setExecutable(Path file, boolean executable) {
        try {
            Set<PosixFilePermission> perms = EnumSet.copyOf(Files.getPosixFilePermissions(file));
            if (executable) {
                perms.add(PosixFilePermission.OWNER_EXECUTE);
                perms.add(PosixFilePermission.GROUP_EXECUTE);
                perms.add(PosixFilePermission.OTHERS_EXECUTE);
            } else {
                perms.remove(PosixFilePermission.OWNER_EXECUTE);
                perms.remove(PosixFilePermission.GROUP_EXECUTE);
                perms.remove(PosixFilePermission.OTHERS_EXECUTE);
            }
            Files.setPosixFilePermissions(file, perms);
        } catch (UnsupportedOperationException | IOException | IllegalArgumentException ignored) {
            // Nicht-POSIX-Dateisystem: Ausführbarkeit wird nur im Index geführt.
        }
    }

    private IndexEntry stageFile(String rel) throws IOException {
        Path file = workTree.resolve(rel);
        int mode;
        byte[] data;
        if (Files.isSymbolicLink(file)) {
            mode = MODE_SYMLINK;
            data = Files.readSymbolicLink(file).toString().getBytes(StandardCharsets.UTF_8);
        } else {
            mode = Files.isExecutable(file) ? MODE_EXECUTABLE : MODE_FILE;
            data = Files.readAllBytes(file);
        }
        String id = writeObject(ObjectType.BLOB, data);
        return statEntry(rel, mode, id, file);
    }

    private static IndexEntry statEntry(String rel, int mode, String id, Path file) throws IOException {
        Map<String, Object> attrs;
        try {
            attrs = Files.readAttributes(file, "unix:*", LinkOption.NOFOLLOW_LINKS);
        } catch (UnsupportedOperationException | IllegalArgumentException e) {
            attrs = new HashMap<>(Files.readAttributes(file, "*", LinkOption.NOFOLLOW_LINKS));
        }
        FileTime mtime = (FileTime) attrs.get("lastModifiedTime");
        FileTime ctime = attrs.get("ctime") instanceof FileTime ft ? ft : mtime;
        long size = ((Number) attrs.getOrDefault("size", 0L)).longValue();
        return new IndexEntry(rel, mode, id, 0,
                (int) ctime.toInstant().getEpochSecond(), ctime.toInstant().getNano(),
                (int) mtime.toInstant().getEpochSecond(), mtime.toInstant().getNano(),
                (int) number(attrs.get("dev")), (int) number(attrs.get("ino")),
                (int) number(attrs.get("uid")), (int) number(attrs.get("gid")), (int) size);
    }

    private static long number(Object o) {
        return o instanceof Number n ? n.longValue() : 0L;
    }

    private List<String> listWorkTreeFiles(Path dir) throws IOException {
        List<String> files = new ArrayList<>();
        Deque<Path> stack = new ArrayDeque<>();
        stack.push(dir);
        while (!stack.isEmpty()) {
            Path d = stack.pop();
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(d)) {
                for (Path p : ds) {
                    if (p.getFileName().toString().equals(".git")) {
                        continue;
                    }
                    if (Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)) {
                        stack.push(p);
                    } else {
                        files.add(workTree.relativize(p).toString().replace('\\', '/'));
                    }
                }
            }
        }
        files.sort(null);
        return files;
    }

    private static String normalizeRel(String raw) {
        String s = raw.replace('\\', '/');
        while (s.startsWith("./")) {
            s = s.substring(2);
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return ".".equals(s) ? "" : s;
    }

    private String writeTreeFromFiles(Map<String, FileState> files) throws IOException {
        TreeMap<String, Object> root = new TreeMap<>();
        for (Map.Entry<String, FileState> e : files.entrySet()) {
            String[] parts = e.getKey().split("/");
            TreeMap<String, Object> node = root;
            for (int i = 0; i < parts.length - 1; i++) {
                @SuppressWarnings("unchecked")
                TreeMap<String, Object> child =
                        (TreeMap<String, Object>) node.computeIfAbsent(parts[i], k -> new TreeMap<String, Object>());
                node = child;
            }
            node.put(parts[parts.length - 1], e.getValue());
        }
        return writeNestedTree(root);
    }

    private String writeNestedTree(TreeMap<String, Object> node) throws IOException {
        List<TreeEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Object> e : node.entrySet()) {
            if (e.getValue() instanceof FileState fs) {
                entries.add(new TreeEntry(fs.mode(), e.getKey(), fs.id()));
            } else {
                @SuppressWarnings("unchecked")
                TreeMap<String, Object> child = (TreeMap<String, Object>) e.getValue();
                entries.add(new TreeEntry(MODE_TREE, e.getKey(), writeNestedTree(child)));
            }
        }
        return writeTree(entries);
    }

    private Map<String, FileState> flattenTree(String treeId) throws IOException {
        Map<String, FileState> out = new TreeMap<>();
        flattenInto(treeId, "", out);
        return out;
    }

    private void flattenInto(String treeId, String prefix, Map<String, FileState> out) throws IOException {
        for (TreeEntry e : readTree(treeId)) {
            if (e.isTree()) {
                flattenInto(e.id(), prefix + e.name() + "/", out);
            } else {
                out.put(prefix + e.name(), new FileState(e.mode(), e.id()));
            }
        }
    }

    private static int compareTreeEntries(TreeEntry a, TreeEntry b) {
        byte[] x = (a.name() + (a.isTree() ? "/" : "")).getBytes(StandardCharsets.UTF_8);
        byte[] y = (b.name() + (b.isTree() ? "/" : "")).getBytes(StandardCharsets.UTF_8);
        return Arrays.compareUnsigned(x, y);
    }

    private static byte[] header(ObjectType type, int length) {
        return (type.label() + " " + length + "\0").getBytes(StandardCharsets.US_ASCII);
    }

    private Path looseObjectPath(String id) {
        return gitDir.resolve("objects").resolve(id.substring(0, 2)).resolve(id.substring(2));
    }

    private static void writeAtomically(Path target, byte[] data) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".lock");
        Files.write(tmp, data);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static int indexOf(byte[] d, byte b, int from) {
        for (int i = from; i < d.length; i++) {
            if (d[i] == b) {
                return i;
            }
        }
        throw new IllegalArgumentException("Byte " + b + " nicht gefunden");
    }

    private static boolean isBinary(byte[] d) {
        int n = Math.min(d.length, 8000);
        for (int i = 0; i < n; i++) {
            if (d[i] == 0) {
                return true;
            }
        }
        return false;
    }

    private static byte[] inflateAll(byte[] compressed) throws IOException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length * 3);
            byte[] buf = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new IOException("Unvollständiger zlib-Strom");
                }
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (DataFormatException e) {
            throw new IOException("Defekter zlib-Strom", e);
        } finally {
            inflater.end();
        }
    }

    // ------------------------------------------------------------------ Pack-Dateien

    private List<PackIndex> packs() throws IOException {
        if (packs == null) {
            List<PackIndex> list = new ArrayList<>();
            Path dir = gitDir.resolve("objects/pack");
            if (Files.isDirectory(dir)) {
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.idx")) {
                    for (Path idx : ds) {
                        String name = idx.getFileName().toString();
                        Path pack = idx.resolveSibling(name.substring(0, name.length() - 4) + ".pack");
                        if (Files.isRegularFile(pack)) {
                            list.add(readPackIndex(idx, pack));
                        }
                    }
                }
            }
            packs = list;
        }
        return packs;
    }

    private PackIndex readPackIndex(Path idx, Path pack) throws IOException {
        ByteBuffer bb = ByteBuffer.wrap(Files.readAllBytes(idx));
        if (bb.getInt() != 0xff744f63 || bb.getInt() != 2) {
            throw new IOException("Nur Pack-Index v2 wird unterstützt: " + idx);
        }
        bb.position(8 + 255 * 4);
        int count = bb.getInt();
        int hl = algorithm.length();
        byte[] hashes = new byte[count * hl];
        bb.get(hashes);
        bb.position(bb.position() + count * 4);
        int offPos = bb.position();
        int largePos = offPos + count * 4;
        long[] offsets = new long[count];
        for (int i = 0; i < count; i++) {
            int o = bb.getInt(offPos + i * 4);
            if (o < 0) {
                offsets[i] = bb.getLong(largePos + (o & 0x7fffffff) * 8);
            } else {
                offsets[i] = o;
            }
        }
        return new PackIndex(pack, hashes, count, offsets);
    }

    private Object[] findInPacks(String id) throws IOException {
        byte[] key = HEX.parseHex(id);
        int hl = algorithm.length();
        for (PackIndex pi : packs()) {
            int lo = 0;
            int hi = pi.count() - 1;
            while (lo <= hi) {
                int mid = (lo + hi) >>> 1;
                int cmp = Arrays.compareUnsigned(pi.hashes(), mid * hl, mid * hl + hl, key, 0, hl);
                if (cmp == 0) {
                    return new Object[] {pi, pi.offsets()[mid]};
                } else if (cmp < 0) {
                    lo = mid + 1;
                } else {
                    hi = mid - 1;
                }
            }
        }
        return null;
    }

    private MappedByteBuffer packMap(Path pack) throws IOException {
        MappedByteBuffer map = packMaps.get(pack);
        if (map == null) {
            try (RandomAccessFile raf = new RandomAccessFile(pack.toFile(), "r");
                 FileChannel ch = raf.getChannel()) {
                map = ch.map(FileChannel.MapMode.READ_ONLY, 0, ch.size());
            }
            packMaps.put(pack, map);
        }
        return map;
    }

    private GitObject readPacked(PackIndex pi, long offset) throws IOException {
        MappedByteBuffer map = packMap(pi.packFile());
        int pos = (int) offset;
        int c = map.get(pos++) & 0xff;
        int typeCode = (c >> 4) & 7;
        long size = c & 15;
        int shift = 4;
        while ((c & 0x80) != 0) {
            c = map.get(pos++) & 0xff;
            size |= (long) (c & 0x7f) << shift;
            shift += 7;
        }
        if (typeCode == 6) {
            c = map.get(pos++) & 0xff;
            long rel = c & 0x7f;
            while ((c & 0x80) != 0) {
                c = map.get(pos++) & 0xff;
                rel = ((rel + 1) << 7) | (c & 0x7f);
            }
            GitObject base = readPacked(pi, offset - rel);
            byte[] delta = inflateAt(map, pos, (int) size);
            return new GitObject(base.type(), applyDelta(base.data(), delta));
        } else if (typeCode == 7) {
            int hl = algorithm.length();
            byte[] baseId = new byte[hl];
            map.get(pos, baseId);
            pos += hl;
            GitObject base = readObject(HEX.formatHex(baseId));
            byte[] delta = inflateAt(map, pos, (int) size);
            return new GitObject(base.type(), applyDelta(base.data(), delta));
        }
        return new GitObject(ObjectType.ofCode(typeCode), inflateAt(map, pos, (int) size));
    }

    private static byte[] inflateAt(MappedByteBuffer map, int pos, int size) throws IOException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(map.slice(pos, map.capacity() - pos));
            byte[] out = new byte[size];
            int n = 0;
            while (n < size) {
                int r = inflater.inflate(out, n, size - n);
                if (r == 0 && (inflater.finished() || inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                n += r;
            }
            if (n != size) {
                throw new IOException("Pack-Objekt unvollständig: " + n + " von " + size);
            }
            return out;
        } catch (DataFormatException e) {
            throw new IOException("Defekter Pack-zlib-Strom", e);
        } finally {
            inflater.end();
        }
    }

    private static byte[] applyDelta(byte[] base, byte[] delta) throws IOException {
        int[] p = {0};
        long srcSize = readVarint(delta, p);
        long dstSize = readVarint(delta, p);
        if (srcSize != base.length) {
            throw new IOException("Delta-Basisgröße passt nicht");
        }
        byte[] out = new byte[(int) dstSize];
        int o = 0;
        int i = p[0];
        while (i < delta.length) {
            int op = delta[i++] & 0xff;
            if ((op & 0x80) != 0) {
                long off = 0;
                long len = 0;
                for (int b = 0; b < 4; b++) {
                    if ((op & (1 << b)) != 0) {
                        off |= (long) (delta[i++] & 0xff) << (8 * b);
                    }
                }
                for (int b = 0; b < 3; b++) {
                    if ((op & (0x10 << b)) != 0) {
                        len |= (long) (delta[i++] & 0xff) << (8 * b);
                    }
                }
                if (len == 0) {
                    len = 0x10000;
                }
                System.arraycopy(base, (int) off, out, o, (int) len);
                o += (int) len;
            } else if (op != 0) {
                System.arraycopy(delta, i, out, o, op);
                i += op;
                o += op;
            } else {
                throw new IOException("Ungültige Delta-Anweisung 0");
            }
        }
        if (o != out.length) {
            throw new IOException("Delta-Zielgröße passt nicht");
        }
        return out;
    }

    private static long readVarint(byte[] d, int[] p) {
        long v = 0;
        int shift = 0;
        int c;
        do {
            c = d[p[0]++] & 0xff;
            v |= (long) (c & 0x7f) << shift;
            shift += 7;
        } while ((c & 0x80) != 0);
        return v;
    }
}
