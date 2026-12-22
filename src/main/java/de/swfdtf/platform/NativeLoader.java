package de.swfdtf.platform;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Entpackt native Bibliotheken (LWJGL) passend zu Betriebssystem und Architektur in ein versioniertes
 * Benutzer-Cache-Verzeichnis und prüft sie per SHA-256, bevor sie geladen werden ({@code #5428}).
 *
 * <p>Die erwarteten Hashes stammen aus dem {@link Source}-Manifest (bei {@link ClasspathSource} die Datei
 * {@code SHA256SUMS} im Plattformordner des JARs). {@link #prepare()} legt {@code <cache>/<version>/<plattform>/}
 * an, entpackt fehlende Dateien atomar (Temp-Datei, Hash prüfen, verschieben) und lässt bereits vorhandene
 * unverändert, sofern ihr Hash stimmt (Zweitstart ohne erneutes Entpacken). Eine abweichende Datei — im Cache
 * manipuliert oder in der Quelle beschädigt — führt zu {@link NativeIntegrityException}; geladen wird nie eine
 * ungeprüfte Datei. Nicht thread-sicher.</p>
 */
public final class NativeLoader {

    /** Systemeigenschaft, die LWJGL das Verzeichnis der Natives mitteilt. */
    public static final String LWJGL_LIBRARY_PATH = "org.lwjgl.librarypath";
    /** Name der Manifest-Datei je Plattformordner. */
    public static final String MANIFEST_NAME = "SHA256SUMS";

    /**
     * Eintrag des Manifests.
     *
     * @param path   relativer Pfad (Schrägstriche)
     * @param sha256 Hex-SHA-256 (Kleinbuchstaben)
     */
    public record Entry(String path, String sha256) {

        /**
         * Normalisiert den Hash auf Kleinbuchstaben.
         *
         * @param path   relativer Pfad (Schrägstriche)
         * @param sha256 Hex-SHA-256
         */
        public Entry {
            Objects.requireNonNull(path, "path");
            sha256 = Objects.requireNonNull(sha256, "sha256").toLowerCase(Locale.ROOT);
        }
    }

    /** Quelle der Natives samt vertrauenswürdigem Manifest. */
    public interface Source {

        /**
         * Kennung der Plattform ({@code macos-arm64}, {@code windows-x64}, {@code linux-arm64} …).
         *
         * @return Kennung
         */
        String platformId();

        /**
         * Manifest der Bibliotheken.
         *
         * @return Einträge
         * @throws IOException bei Lesefehlern
         */
        List<Entry> entries() throws IOException;

        /**
         * Öffnet den Inhalt eines Eintrags.
         *
         * @param entry Eintrag
         * @return Datenstrom (vom Aufrufer zu schließen)
         * @throws IOException wenn nicht lesbar
         */
        InputStream open(Entry entry) throws IOException;
    }

    /** Lädt eine native Bibliothek per absolutem Pfad (Standard: {@link System#load(String)}). */
    @FunctionalInterface
    public interface LibraryLoader {

        /**
         * Lädt die Datei.
         *
         * @param absolutePath absoluter Pfad
         */
        void load(String absolutePath);
    }

    /**
     * Ergebnis von {@link #prepare()}.
     *
     * @param directory Verzeichnis der Natives
     * @param extracted Anzahl neu entpackter Dateien
     * @param reused    Anzahl unverändert wiederverwendeter Dateien
     */
    public record Result(Path directory, int extracted, int reused) {
    }

    /** Natives aus {@code <root>/<plattform>/} im Klassenpfad (JAR). */
    public static final class ClasspathSource implements Source {

        private final ClassLoader loader;
        private final String root;
        private final String platformId;

        /**
         * Erzeugt die Quelle.
         *
         * @param loader     Klassenlader
         * @param root       Ressourcenwurzel ohne Schrägstrich am Anfang/Ende
         * @param platformId Plattformkennung
         */
        public ClasspathSource(ClassLoader loader, String root, String platformId) {
            this.loader = Objects.requireNonNull(loader, "loader");
            this.root = Objects.requireNonNull(root, "root");
            this.platformId = Objects.requireNonNull(platformId, "platformId");
        }

        @Override
        public String platformId() {
            return platformId;
        }

        @Override
        public List<Entry> entries() throws IOException {
            try (InputStream in = loader.getResourceAsStream(base() + MANIFEST_NAME)) {
                if (in == null) {
                    throw new IOException("Manifest fehlt: " + base() + MANIFEST_NAME);
                }
                return parseManifest(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }

        @Override
        public InputStream open(Entry entry) throws IOException {
            InputStream in = loader.getResourceAsStream(base() + entry.path());
            if (in == null) {
                throw new IOException("Native fehlt im Klassenpfad: " + base() + entry.path());
            }
            return in;
        }

        private String base() {
            return root + "/" + platformId + "/";
        }
    }

    private final Path cacheRoot;
    private final String version;
    private final Source source;
    private final LibraryLoader libraryLoader;
    private final Consumer<String> log;
    private List<Entry> manifest;
    private Path directory;

    /**
     * Erzeugt den Lader.
     *
     * @param cacheRoot     Cache-Wurzel (siehe {@link #defaultCacheRoot})
     * @param version       Engine-/Natives-Version (eigener Unterordner je Version)
     * @param source        Quelle samt Manifest
     * @param libraryLoader lädt Bibliotheken
     * @param log           Protokollsenke (Deutsch, eine Zeile je Ereignis)
     */
    public NativeLoader(Path cacheRoot, String version, Source source, LibraryLoader libraryLoader,
                        Consumer<String> log) {
        this.cacheRoot = Objects.requireNonNull(cacheRoot, "cacheRoot");
        this.version = Objects.requireNonNull(version, "version");
        this.source = Objects.requireNonNull(source, "source");
        this.libraryLoader = Objects.requireNonNull(libraryLoader, "libraryLoader");
        this.log = Objects.requireNonNull(log, "log");
    }

    /**
     * Plattformkennung aus Betriebssystem und Architektur.
     *
     * @param osName {@code os.name}
     * @param arch   {@code os.arch}
     * @return z. B. {@code macos-arm64}
     */
    public static String platformId(String osName, String arch) {
        String os = osName.toLowerCase(Locale.ROOT);
        String family = os.contains("mac") || os.contains("darwin") ? "macos" : os.contains("win") ? "windows"
                : "linux";
        String a = arch.toLowerCase(Locale.ROOT);
        String cpu = a.contains("aarch64") || a.contains("arm64") ? "arm64" : a.contains("arm") ? "arm32"
                : a.contains("riscv64") ? "riscv64" : a.contains("64") ? "x64" : "x86";
        return family + "-" + cpu;
    }

    /**
     * Benutzer-Cache-Wurzel nach Betriebssystemkonvention.
     *
     * @param osName {@code os.name}
     * @param home   Benutzerverzeichnis
     * @param env    Umgebungsvariable ({@code LOCALAPPDATA}, {@code XDG_CACHE_HOME}) oder {@code null}
     * @return Wurzel
     */
    public static Path defaultCacheRoot(String osName, Path home, UnaryOperator<String> env) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) {
            return home.resolve("Library").resolve("Caches").resolve("KAGAYAKI").resolve("natives");
        }
        if (os.contains("win")) {
            String local = env.apply("LOCALAPPDATA");
            Path base = local == null || local.isBlank() ? home.resolve("AppData").resolve("Local") : Path.of(local);
            return base.resolve("KAGAYAKI").resolve("cache").resolve("natives");
        }
        String xdg = env.apply("XDG_CACHE_HOME");
        Path base = xdg == null || xdg.isBlank() ? home.resolve(".cache") : Path.of(xdg);
        return base.resolve("kagayaki").resolve("natives");
    }

    /**
     * Parst ein Manifest im Format {@code <sha256>  <pfad>} (eine Zeile je Datei, {@code #} = Kommentar).
     *
     * @param text Manifest-Text
     * @return Einträge
     */
    public static List<Entry> parseManifest(String text) {
        List<Entry> entries = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            String[] parts = trimmed.split("\\s+", 2);
            if (parts.length != 2 || parts[0].length() != 64) {
                throw new IllegalArgumentException("Ungültige Manifest-Zeile: " + line);
            }
            entries.add(new Entry(parts[1].strip().replace('\\', '/'), parts[0]));
        }
        return entries;
    }

    /**
     * Berechnet den SHA-256 einer Datei.
     *
     * @param file Datei
     * @return Hex-String
     * @throws IOException bei Lesefehlern
     */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest = newDigest();
        try (InputStream in = new DigestInputStream(Files.newInputStream(file), digest)) {
            in.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Stellt sicher, dass alle Natives im Cache liegen und stimmen; entpackt nur Fehlendes.
     *
     * @return Ergebnis
     * @throws NativeIntegrityException wenn eine vorhandene oder entpackte Datei nicht zum Manifest passt
     * @throws UncheckedIOException     bei E/A-Fehlern
     */
    public Result prepare() {
        try {
            manifest = List.copyOf(source.entries());
            directory = cacheRoot.resolve(version).resolve(source.platformId()).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            int extracted = 0;
            int reused = 0;
            for (Entry entry : manifest) {
                Path target = resolve(entry);
                if (Files.exists(target)) {
                    verify(entry, target);
                    reused++;
                } else {
                    extract(entry, target);
                    extracted++;
                }
            }
            log.accept("Natives " + source.platformId() + ": " + extracted + " entpackt, " + reused
                    + " wiederverwendet (" + directory + ")");
            return new Result(directory, extracted, reused);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Prüft die Datei erneut per SHA-256 und lädt sie danach.
     *
     * @param relativePath Pfad laut Manifest
     * @throws NativeIntegrityException bei Hash-Abweichung (die Datei wird nicht geladen)
     * @throws IllegalStateException    wenn {@link #prepare()} nicht aufgerufen wurde oder der Pfad unbekannt ist
     */
    public void load(String relativePath) {
        if (manifest == null) {
            throw new IllegalStateException("prepare() nicht aufgerufen");
        }
        Entry entry = manifest.stream().filter(e -> e.path().equals(relativePath)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Nicht im Manifest: " + relativePath));
        Path target = resolve(entry);
        try {
            verify(entry, target);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        libraryLoader.load(target.toString());
    }

    /**
     * Setzt {@value #LWJGL_LIBRARY_PATH} auf das Cache-Verzeichnis, damit LWJGL die geprüften Dateien verwendet.
     * Vorher muss {@link #prepare()} erfolgreich gewesen sein.
     */
    public void configureLwjgl() {
        if (directory == null) {
            throw new IllegalStateException("prepare() nicht aufgerufen");
        }
        System.setProperty(LWJGL_LIBRARY_PATH, directory.toString());
    }

    private Path resolve(Entry entry) {
        Path target = directory.resolve(entry.path()).normalize();
        if (!target.startsWith(directory)) {
            throw new NativeIntegrityException(entry.path(), "Pfad verlässt das Cache-Verzeichnis: " + entry.path());
        }
        return target;
    }

    private void verify(Entry entry, Path file) throws IOException {
        String actual = sha256(file);
        if (!actual.equals(entry.sha256())) {
            throw new NativeIntegrityException(entry.path(), "SHA-256 von " + entry.path() + " weicht ab (erwartet "
                    + entry.sha256() + ", gefunden " + actual + ") — Datei wird nicht geladen");
        }
    }

    private void extract(Entry entry, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), ".extract-", ".tmp");
        try {
            MessageDigest digest = newDigest();
            try (InputStream in = new DigestInputStream(source.open(entry), digest)) {
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            }
            String actual = HexFormat.of().formatHex(digest.digest());
            if (!actual.equals(entry.sha256())) {
                throw new NativeIntegrityException(entry.path(), "Quelle von " + entry.path()
                        + " stimmt nicht mit dem Manifest überein (SHA-256 " + actual + ")");
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
