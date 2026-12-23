package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.swfdtf.state.Ed25519;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.InvalidKeyException;
import java.security.KeyPair;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Client der vJava-Paket-Registry ({@code #5365}): Suchen, Installieren und Veröffentlichen von Bibliotheken mit
 * Ed25519-Signaturen und Lockfile {@code vjava.lock}.
 *
 * <p>Die Registry ist ein schlichter Dateibaum ({@code index.json} und {@code packages/<name>/<version>.zip}), der
 * aus einem Verzeichnis oder per HTTP ({@code GET}/{@code PUT}) bedient wird. Der erste installierte Herausgeber-
 * Schlüssel eines Pakets wird im Lockfile festgeschrieben; spätere Versionen mit anderem Schlüssel werden
 * abgelehnt. Archive sind bytegleich reproduzierbar.</p>
 */
public final class VJavaPackageClient {

    /** Name des Lockfiles im Projektverzeichnis. */
    public static final String LOCK_FILE = "vjava.lock";
    /** Name des Paketmanifests im Paketverzeichnis. */
    public static final String MANIFEST_FILE = "vjava.package.json";
    /** Installationsverzeichnis im Projekt. */
    public static final String PACKAGES_DIR = "vjava_packages";

    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9_-]{0,63}");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final long MAX_UNPACKED_BYTES = 64L << 20;

    private final Registry registry;

    /**
     * Erzeugt einen Client.
     *
     * @param registry Registry
     */
    public VJavaPackageClient(Registry registry) {
        this.registry = registry;
    }

    /** Transport zur Registry. */
    public interface Registry {
        /**
         * Liest eine Datei.
         *
         * @param path relativer Pfad
         * @return Inhalt oder {@code null}, wenn die Datei fehlt
         * @throws IOException bei Transportfehlern
         */
        byte[] read(String path) throws IOException;

        /**
         * Schreibt eine Datei.
         *
         * @param path relativer Pfad
         * @param data Inhalt
         * @throws IOException bei Transportfehlern
         */
        void write(String path, byte[] data) throws IOException;

        /**
         * Registry in einem Verzeichnis.
         *
         * @param root Wurzel
         * @return Registry
         */
        static Registry directory(Path root) {
            return new Registry() {
                @Override
                public byte[] read(String path) throws IOException {
                    Path file = root.resolve(path);
                    return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
                }

                @Override
                public void write(String path, byte[] data) throws IOException {
                    Path file = root.resolve(path);
                    Files.createDirectories(file.getParent());
                    Files.write(file, data);
                }
            };
        }

        /**
         * Registry hinter einer HTTP-Basisadresse.
         *
         * @param base Basisadresse (mit abschließendem Schrägstrich)
         * @return Registry
         */
        static Registry http(URI base) {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            return new Registry() {
                @Override
                public byte[] read(String path) throws IOException {
                    HttpResponse<byte[]> response = send(HttpRequest.newBuilder(base.resolve(path)).GET());
                    if (response.statusCode() == 404) {
                        return null;
                    }
                    check(response, path);
                    return response.body();
                }

                @Override
                public void write(String path, byte[] data) throws IOException {
                    check(send(HttpRequest.newBuilder(base.resolve(path))
                            .PUT(HttpRequest.BodyPublishers.ofByteArray(data))), path);
                }

                private HttpResponse<byte[]> send(HttpRequest.Builder request) throws IOException {
                    try {
                        return client.send(request.timeout(Duration.ofSeconds(30)).build(),
                                HttpResponse.BodyHandlers.ofByteArray());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Registry-Anfrage unterbrochen", e);
                    }
                }

                private void check(HttpResponse<byte[]> response, String path) throws IOException {
                    if (response.statusCode() / 100 != 2) {
                        throw new IOException("Registry antwortet " + response.statusCode() + " für " + path);
                    }
                }
            };
        }
    }

    /**
     * Paketmanifest.
     *
     * @param name         Paketname
     * @param version      SemVer-Version
     * @param description  Kurzbeschreibung
     * @param license      SPDX-Lizenzkennung
     * @param dependencies Abhängigkeiten: Name auf SemVer-Bereich
     */
    public record Manifest(String name, String version, String description, String license,
                           Map<String, String> dependencies) {
        /** Normalisiert optionale Felder und prüft Name und Version. */
        public Manifest {
            if (name == null || !NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("Ungültiger Paketname: " + name);
            }
            SemVer.Version.parse(version);
            description = description == null ? "" : description;
            license = license == null ? "" : license;
            dependencies = dependencies == null ? Map.of() : new TreeMap<>(dependencies);
        }
    }

    /**
     * Registry-Eintrag einer Version.
     *
     * @param manifest  Manifest
     * @param sha256    Prüfsumme des Archivs (hex)
     * @param publicKey Ed25519-Schlüssel des Herausgebers (Base64, roh)
     * @param signature Signatur über Manifest und Prüfsumme (Base64)
     */
    public record Release(Manifest manifest, String sha256, String publicKey, String signature) {
    }

    /**
     * Gesperrte Version im Lockfile.
     *
     * @param version      Version
     * @param sha256       Prüfsumme des Archivs
     * @param publicKey    festgeschriebener Herausgeber-Schlüssel
     * @param license      Lizenz
     * @param dependencies Abhängigkeiten
     */
    public record Locked(String version, String sha256, String publicKey, String license,
                         Map<String, String> dependencies) {
    }

    private record Index(List<Release> releases) {
    }

    private record Lock(int lockVersion, Map<String, String> requirements, Map<String, Locked> packages) {
    }

    /**
     * Veröffentlicht ein Paketverzeichnis.
     *
     * @param packageDir Verzeichnis mit {@value #MANIFEST_FILE}
     * @param keys       Ed25519-Schlüsselpaar des Herausgebers
     * @return Registry-Eintrag
     * @throws IOException bei Fehlern, vorhandener Version oder fremdem Herausgeber
     */
    public Release publish(Path packageDir, KeyPair keys) throws IOException {
        Manifest raw = GSON.fromJson(Files.readString(packageDir.resolve(MANIFEST_FILE)), Manifest.class);
        Manifest manifest = new Manifest(raw.name(), raw.version(), raw.description(), raw.license(),
                raw.dependencies());
        String publicKey = Base64.getEncoder().encodeToString(Ed25519.rawPublicKey(keys.getPublic()));
        List<Release> releases = new ArrayList<>(index());
        for (Release r : releases) {
            if (!r.manifest().name().equals(manifest.name())) {
                continue;
            }
            if (!r.publicKey().equals(publicKey)) {
                throw new IOException("Paket " + manifest.name() + " gehört einem anderen Herausgeber");
            }
            if (r.manifest().version().equals(manifest.version())) {
                throw new IOException("Version " + manifest.version() + " ist bereits veröffentlicht");
            }
        }
        byte[] archive = pack(packageDir);
        String sha = sha256(archive);
        Release release;
        try {
            release = new Release(manifest, sha, publicKey, Base64.getEncoder()
                    .encodeToString(Ed25519.sign(keys.getPrivate(), signedBytes(manifest, sha))));
        } catch (InvalidKeyException e) {
            throw new IOException("Ungültiger Signaturschlüssel", e);
        }
        registry.write(archivePath(manifest.name(), manifest.version()), archive);
        releases.add(release);
        releases.sort(Comparator.comparing((Release r) -> r.manifest().name())
                .thenComparing(r -> SemVer.Version.parse(r.manifest().version())));
        registry.write("index.json", GSON.toJson(new Index(releases)).getBytes(StandardCharsets.UTF_8));
        return release;
    }

    /**
     * Sucht Pakete nach Name oder Beschreibung.
     *
     * @param query Suchbegriff (ohne Beachtung der Groß-/Kleinschreibung)
     * @return neueste passende Version je Paket
     * @throws IOException bei Transportfehlern
     */
    public List<Manifest> search(String query) throws IOException {
        String q = query.toLowerCase(Locale.ROOT);
        Map<String, Manifest> newest = new TreeMap<>();
        for (Release r : index()) {
            Manifest m = r.manifest();
            if ((m.name() + " " + m.description()).toLowerCase(Locale.ROOT).contains(q)) {
                newest.merge(m.name(), m, (a, b) -> SemVer.Version.parse(a.version())
                        .compareTo(SemVer.Version.parse(b.version())) >= 0 ? a : b);
            }
        }
        return List.copyOf(newest.values());
    }

    /**
     * Liefert die höchste veröffentlichte Version eines Pakets.
     *
     * @param name Paketname
     * @return Version oder {@code null}
     * @throws IOException bei Transportfehlern
     */
    public String latestVersion(String name) throws IOException {
        return index().stream().filter(r -> r.manifest().name().equals(name))
                .map(r -> SemVer.Version.parse(r.manifest().version()))
                .max(Comparator.naturalOrder()).map(SemVer.Version::toString).orElse(null);
    }

    /**
     * Installiert ein Paket samt Abhängigkeiten und aktualisiert das Lockfile. Bereits gesperrte Versionen bleiben,
     * solange sie alle Bereiche erfüllen.
     *
     * @param project Projektverzeichnis
     * @param name    Paketname
     * @param range   SemVer-Bereich
     * @return gesperrte Pakete (Name auf Eintrag)
     * @throws IOException bei unauflösbaren Bereichen, falscher Prüfsumme oder Signatur
     */
    public Map<String, Locked> install(Path project, String name, String range) throws IOException {
        Lock previous = readLockFile(project);
        Map<String, String> requirements = new TreeMap<>(previous.requirements());
        requirements.put(name, range);
        List<Release> releases = index();
        Map<String, Release> selected = resolve(requirements, previous.packages(), releases);
        Map<String, Locked> locked = new TreeMap<>();
        Map<String, byte[]> archives = new LinkedHashMap<>();
        for (Release r : selected.values()) {
            String pkg = r.manifest().name();
            Locked old = previous.packages().get(pkg);
            if (old != null && !old.publicKey().equals(r.publicKey())) {
                throw new IOException("Herausgeber-Schlüssel von " + pkg + " hat sich geändert");
            }
            if (old != null && old.version().equals(r.manifest().version()) && !old.sha256().equals(r.sha256())) {
                throw new IOException("Prüfsumme von " + pkg + " weicht vom Lockfile ab");
            }
            archives.put(pkg, fetch(r));
            locked.put(pkg, new Locked(r.manifest().version(), r.sha256(), r.publicKey(), r.manifest().license(),
                    r.manifest().dependencies()));
        }
        // Erst nach allen Prüfungen wird das Projekt verändert.
        for (Map.Entry<String, byte[]> e : archives.entrySet()) {
            unpack(e.getValue(), project.resolve(PACKAGES_DIR).resolve(e.getKey()));
        }
        for (String stale : previous.packages().keySet()) {
            if (!locked.containsKey(stale) && NAME.matcher(stale).matches()) {
                delete(project.resolve(PACKAGES_DIR).resolve(stale));
            }
        }
        Files.writeString(project.resolve(LOCK_FILE), GSON.toJson(new Lock(1, requirements, locked)) + "\n");
        return locked;
    }

    /**
     * Stellt den im Lockfile festgehaltenen Stand her, ohne Versionen neu aufzulösen.
     *
     * @param project Projektverzeichnis
     * @throws IOException wenn eine Datei nicht zum Lockfile passt
     */
    public void installLocked(Path project) throws IOException {
        Map<String, byte[]> archives = new LinkedHashMap<>();
        for (Map.Entry<String, Locked> e : readLockFile(project).packages().entrySet()) {
            Locked locked = e.getValue();
            byte[] archive = registry.read(archivePath(e.getKey(), locked.version()));
            if (archive == null || !sha256(archive).equals(locked.sha256())) {
                throw new IOException("Archiv von " + e.getKey() + " passt nicht zum Lockfile");
            }
            archives.put(e.getKey(), archive);
        }
        for (Map.Entry<String, byte[]> e : archives.entrySet()) {
            unpack(e.getValue(), project.resolve(PACKAGES_DIR).resolve(e.getKey()));
        }
    }

    /**
     * Liest die gesperrten Pakete eines Projekts.
     *
     * @param project Projektverzeichnis
     * @return Name auf Eintrag (leer ohne Lockfile)
     * @throws IOException bei Lesefehlern
     */
    public static Map<String, Locked> readLock(Path project) throws IOException {
        return readLockFile(project).packages();
    }

    private static Lock readLockFile(Path project) throws IOException {
        Path file = project.resolve(LOCK_FILE);
        if (!Files.isRegularFile(file)) {
            return new Lock(1, new TreeMap<>(), new TreeMap<>());
        }
        Lock lock = GSON.fromJson(Files.readString(file), Lock.class);
        for (String name : lock.packages().keySet()) {
            if (!NAME.matcher(name).matches()) {
                throw new IOException("Ungültiger Paketname im Lockfile: " + name);
            }
        }
        return new Lock(lock.lockVersion(), new TreeMap<>(lock.requirements()), new TreeMap<>(lock.packages()));
    }

    private List<Release> index() throws IOException {
        byte[] data = registry.read("index.json");
        if (data == null) {
            return List.of();
        }
        List<Release> out = new ArrayList<>();
        for (Release r : GSON.fromJson(new String(data, StandardCharsets.UTF_8), Index.class).releases()) {
            Manifest m = r.manifest();
            // Gson umgeht die Record-Prüfungen nicht, aber fehlende Felder sollen früh auffallen.
            out.add(new Release(new Manifest(m.name(), m.version(), m.description(), m.license(), m.dependencies()),
                    r.sha256(), r.publicKey(), r.signature()));
        }
        return out;
    }

    private static Map<String, Release> resolve(Map<String, String> requirements, Map<String, Locked> previous,
                                                List<Release> releases) throws IOException {
        Map<String, List<String>> ranges = new TreeMap<>();
        requirements.forEach((n, r) -> ranges.computeIfAbsent(n, k -> new ArrayList<>()).add(r));
        Deque<String> open = new ArrayDeque<>(ranges.keySet());
        Map<String, Release> selected = new TreeMap<>();
        while (!open.isEmpty()) {
            String name = open.poll();
            List<SemVer.Range> wanted = ranges.get(name).stream().map(SemVer.Range::parse).toList();
            Locked locked = previous.get(name);
            Release best = null;
            for (Release r : releases) {
                SemVer.Version v = SemVer.Version.parse(r.manifest().version());
                if (!r.manifest().name().equals(name) || !wanted.stream().allMatch(w -> w.contains(v))) {
                    continue;
                }
                if (locked != null && locked.version().equals(r.manifest().version())) {
                    best = r;
                    break;
                }
                if (best == null || v.compareTo(SemVer.Version.parse(best.manifest().version())) > 0) {
                    best = r;
                }
            }
            if (best == null) {
                throw new IOException("Keine Version von " + name + " erfüllt " + ranges.get(name));
            }
            Release old = selected.put(name, best);
            if (old != null && old.equals(best)) {
                continue;
            }
            best.manifest().dependencies().forEach((dep, range) -> {
                List<String> list = ranges.computeIfAbsent(dep, k -> new ArrayList<>());
                if (!list.contains(range)) {
                    list.add(range);
                    open.add(dep);
                } else if (!selected.containsKey(dep)) {
                    open.add(dep);
                }
            });
        }
        return selected;
    }

    private byte[] fetch(Release release) throws IOException {
        Manifest m = release.manifest();
        byte[] archive = registry.read(archivePath(m.name(), m.version()));
        if (archive == null || !sha256(archive).equals(release.sha256())) {
            throw new IOException("Prüfsumme von " + m.name() + " " + m.version() + " stimmt nicht");
        }
        boolean valid;
        try {
            valid = Ed25519.verify(Ed25519.publicKeyFromRaw(Base64.getDecoder().decode(release.publicKey())),
                    signedBytes(m, release.sha256()), Base64.getDecoder().decode(release.signature()));
        } catch (IllegalArgumentException e) {
            valid = false;
        }
        if (!valid) {
            throw new IOException("Signatur von " + m.name() + " " + m.version() + " ist ungültig");
        }
        return archive;
    }

    private static byte[] signedBytes(Manifest m, String sha) {
        return String.join("\n", "vjava-package-v1", m.name(), m.version(), m.license(),
                new Gson().toJson(new TreeMap<>(m.dependencies())), sha).getBytes(StandardCharsets.UTF_8);
    }

    private static String archivePath(String name, String version) {
        return "packages/" + name + "/" + version + ".zip";
    }

    private static byte[] pack(Path dir) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(dir)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".vjava") || p.getFileName().toString().equals(MANIFEST_FILE))
                    .toList();
        }
        Map<String, Path> sorted = new TreeMap<>();
        files.forEach(p -> sorted.put(dir.relativize(p).toString().replace('\\', '/'), p));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, Path> e : sorted.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTime(315_532_800_000L);
                zip.putNextEntry(entry);
                zip.write(Files.readAllBytes(e.getValue()));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static void unpack(byte[] archive, Path target) throws IOException {
        delete(target);
        Files.createDirectories(target);
        Path root = target.toAbsolutePath().normalize();
        long total = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive), StandardCharsets.UTF_8)) {
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                Path file = root.resolve(e.getName()).normalize();
                if (e.isDirectory() || !file.startsWith(root) || file.equals(root)) {
                    throw new IOException("Unzulässiger Archiveintrag: " + e.getName());
                }
                byte[] data = zip.readNBytes((int) (MAX_UNPACKED_BYTES - total) + 1);
                total += data.length;
                if (total > MAX_UNPACKED_BYTES) {
                    throw new IOException("Archiv ist entpackt zu groß");
                }
                Files.createDirectories(file.getParent());
                Files.write(file, data);
            }
        }
    }

    private static void delete(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 fehlt", e);
        }
    }
}
