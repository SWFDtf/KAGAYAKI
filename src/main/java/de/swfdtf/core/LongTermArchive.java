package de.swfdtf.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Prototyp eines Langzeitarchivierungs-Profils ({@code #5616}): ein ZIP-Archiv mit Projekt, Engine-Klassenpfad,
 * eigener per {@code jlink} erzeugter Java-Laufzeit, Emulationsdokumentation und SHA-256-Manifest.
 *
 * <p>{@link #launch} entpackt das Archiv in eine leere Sandbox, prüft jede Datei gegen das Manifest und startet das
 * Projekt ausschließlich mit den archivierten Dateien: eigene Laufzeit, eigener Klassenpfad, leere Umgebung sowie
 * {@code user.home} und {@code java.io.tmpdir} in der Sandbox. Nicht isoliert werden Kernel, Systembibliotheken und
 * Netzwerk; dafür nennt die Emulationsdokumentation die nötige Plattform.</p>
 */
public final class LongTermArchive {

    /** Name des Manifests im Archiv. */
    public static final String MANIFEST = "ARCHIVE.manifest";

    /** Name der Emulationsdokumentation im Archiv. */
    public static final String EMULATION_DOC = "EMULATION.md";

    /** Version des Archivformats. */
    public static final int FORMAT_VERSION = 1;

    private static final String MAIN_CLASS_KEY = "#main=";
    private static final List<String> MODULES =
            List.of("java.se", "jdk.compiler", "jdk.unsupported", "jdk.management", "jdk.zipfs");
    private static final Set<String> SKIPPED_PROJECT_DIRS = Set.of("saves", "build", "dist", ".git", ".gradle");

    private LongTermArchive() {
    }

    /**
     * Ergebnis eines Starts aus dem Archiv.
     *
     * @param exitCode    Exit-Code des Kindprozesses
     * @param output      Standard- und Fehlerausgabe
     * @param javaCommand verwendete, archivierte {@code java}-Datei
     * @param command     vollständige Kommandozeile
     */
    public record LaunchResult(int exitCode, String output, Path javaCommand, List<String> command) {
    }

    /**
     * Erzeugt das Archiv.
     *
     * @param projectDir Projektverzeichnis
     * @param classpath  Jars und Klassenverzeichnisse der Laufzeit, in Suchreihenfolge
     * @param mainClass  Einstiegsklasse aus dem Klassenpfad
     * @param archive    Zieldatei
     * @throws IOException bei Lese-, Schreib- oder {@code jlink}-Fehlern
     */
    public static void create(Path projectDir, List<Path> classpath, String mainClass, Path archive)
            throws IOException {
        if (!Files.isDirectory(projectDir)) {
            throw new IOException("Projektverzeichnis fehlt: " + projectDir);
        }
        Path work = Files.createTempDirectory("kgy-archive");
        try {
            Path runtime = work.resolve("jre");
            jlink(runtime);
            Map<String, String> hashes = new LinkedHashMap<>();
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
                addTree(zip, hashes, projectDir, "project/", SKIPPED_PROJECT_DIRS);
                List<String> libraries = new ArrayList<>();
                for (int i = 0; i < classpath.size(); i++) {
                    Path entry = classpath.get(i);
                    String base = String.format(Locale.ROOT, "lib/%03d-", i) + entry.getFileName();
                    if (Files.isDirectory(entry)) {
                        addTree(zip, hashes, entry, base + "/", Set.of());
                    } else {
                        addFile(zip, hashes, entry, base);
                    }
                    libraries.add(base);
                }
                addTree(zip, hashes, runtime, "jre/", Set.of());
                addText(zip, hashes, EMULATION_DOC, emulationDoc(mainClass, libraries));
                StringBuilder manifest = new StringBuilder("#format=" + FORMAT_VERSION + "\n");
                manifest.append(MAIN_CLASS_KEY).append(mainClass).append('\n');
                libraries.forEach(library -> manifest.append("#lib=").append(library).append('\n'));
                hashes.forEach((name, hash) -> manifest.append(hash).append("  ").append(name).append('\n'));
                zip.putNextEntry(new ZipEntry(MANIFEST));
                zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        } finally {
            deleteTree(work);
        }
    }

    /**
     * Entpackt, prüft und startet das Archiv in einer isolierten Sandbox.
     *
     * @param archive        Archivdatei
     * @param sandbox        leeres oder noch nicht vorhandenes Verzeichnis
     * @param arguments      Programmargumente; {@code {project}} wird durch den Projektpfad der Sandbox ersetzt
     * @param timeoutSeconds Zeitlimit des Kindprozesses
     * @return Ergebnis des Laufs
     * @throws IOException          bei beschädigtem Archiv, Zeitüberschreitung oder Startfehler
     * @throws InterruptedException wenn das Warten unterbrochen wird
     */
    public static LaunchResult launch(Path archive, Path sandbox, List<String> arguments, long timeoutSeconds)
            throws IOException, InterruptedException {
        Path root = Files.createDirectories(sandbox).toRealPath();
        try (Stream<Path> existing = Files.list(root)) {
            if (existing.findAny().isPresent()) {
                throw new IOException("Sandbox ist nicht leer: " + root);
            }
        }
        List<String> manifest = extractAndVerify(archive, root);
        String mainClass = null;
        List<String> libraries = new ArrayList<>();
        for (String line : manifest) {
            if (line.startsWith(MAIN_CLASS_KEY)) {
                mainClass = line.substring(MAIN_CLASS_KEY.length());
            } else if (line.startsWith("#lib=")) {
                libraries.add(root.resolve(line.substring("#lib=".length())).toString());
            }
        }
        if (mainClass == null) {
            throw new IOException("Manifest ohne Einstiegsklasse");
        }
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        Path java = root.resolve("jre/bin/" + (windows ? "java.exe" : "java"));
        executable(java);
        executable(root.resolve("jre/lib/jspawnhelper"));
        Path home = Files.createDirectories(root.resolve("home"));
        Path tmp = Files.createDirectories(root.resolve("tmp"));
        Path project = root.resolve("project");

        List<String> command = new ArrayList<>();
        command.add(java.toString());
        if (System.getProperty("os.name", "").startsWith("Mac")) {
            command.add("-XstartOnFirstThread");
        }
        command.add("-Duser.home=" + home);
        command.add("-Djava.io.tmpdir=" + tmp);
        command.add("-cp");
        command.add(String.join(File.pathSeparator, libraries));
        command.add(mainClass);
        for (String argument : arguments) {
            command.add(argument.replace("{project}", project.toString()));
        }

        Path log = root.resolve("launch.log");
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(project.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        builder.environment().clear();
        Process process = builder.start();
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("Zeitlimit überschritten: " + Files.readString(log, StandardCharsets.UTF_8));
        }
        return new LaunchResult(process.exitValue(), Files.readString(log, StandardCharsets.UTF_8), java,
                List.copyOf(command));
    }

    private static List<String> extractAndVerify(Path archive, Path root) throws IOException {
        Map<String, String> actual = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                Path target = root.resolve(entry.getName()).normalize();
                if (!target.startsWith(root)) {
                    throw new IOException("Pfad verlässt die Sandbox: " + entry.getName());
                }
                Files.createDirectories(target.getParent());
                MessageDigest digest = sha256();
                try (OutputStream out = new DigestOutputStream(Files.newOutputStream(target), digest)) {
                    zip.transferTo(out);
                }
                actual.put(entry.getName(), HexFormat.of().formatHex(digest.digest()));
            }
        }
        if (actual.remove(MANIFEST) == null) {
            throw new IOException("Manifest fehlt");
        }
        List<String> lines = Files.readAllLines(root.resolve(MANIFEST), StandardCharsets.UTF_8);
        int listed = 0;
        for (String line : lines) {
            if (line.startsWith("#") || line.isBlank()) {
                continue;
            }
            String name = line.substring(line.indexOf("  ") + 2);
            String expected = line.substring(0, line.indexOf("  "));
            if (!expected.equals(actual.get(name))) {
                throw new IOException("Prüfsumme falsch oder Datei fehlt: " + name);
            }
            listed++;
        }
        if (listed != actual.size()) {
            throw new IOException("Archiv enthält nicht gelistete Dateien");
        }
        return lines;
    }

    private static void jlink(Path output) throws IOException {
        ToolProvider jlink = ToolProvider.findFirst("jlink")
                .orElseThrow(() -> new IOException("jlink fehlt (JDK nötig)"));
        StringWriter messages = new StringWriter();
        PrintWriter writer = new PrintWriter(messages);
        int code = jlink.run(writer, writer, "--add-modules", String.join(",", MODULES),
                "--no-header-files", "--no-man-pages", "--output", output.toString());
        if (code != 0) {
            throw new IOException("jlink fehlgeschlagen: " + messages);
        }
    }

    private static String emulationDoc(String mainClass, List<String> libraries) {
        return "# Emulationsdokumentation (Archivformat " + FORMAT_VERSION + ")\n\n"
                + "## Referenzumgebung\n"
                + "- Betriebssystem: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + "\n"
                + "- Prozessorarchitektur: " + System.getProperty("os.arch") + "\n"
                + "- Java-Laufzeit: " + System.getProperty("java.version") + " (im Archiv unter `jre/`)\n\n"
                + "## Start\n"
                + "1. Archiv (ZIP, Deflate) in ein leeres Verzeichnis entpacken.\n"
                + "2. SHA-256 jeder Datei gegen `" + MANIFEST + "` prüfen.\n"
                + "3. `jre/bin/java` ausführbar machen; unter macOS `-XstartOnFirstThread` angeben.\n"
                + "4. Klasse `" + mainClass + "` mit folgendem Klassenpfad starten, Arbeitsverzeichnis `project/`:\n"
                + libraries.stream().map(library -> "   - " + library + "\n").reduce("", String::concat)
                + "\n## Emulation\n"
                + "Ist die Zielplattform nicht mehr verfügbar, wird sie in einer virtuellen Maschine nachgebildet "
                + "(z. B. QEMU mit passender Architektur). Das Spielskript liegt als UTF-8-Text unter `project/` "
                + "und bleibt auch ohne Laufzeit lesbar.\n";
    }

    private static void addTree(ZipOutputStream zip, Map<String, String> hashes, Path dir, String prefix,
                                Set<String> skipped) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(dir, FileVisitOption.FOLLOW_LINKS)) {
            files = walk.filter(Files::isRegularFile).sorted().toList();
        }
        for (Path file : files) {
            Path relative = dir.relativize(file);
            boolean skip = relative.getNameCount() > 1 && skipped.contains(relative.getName(0).toString());
            if (!skip) {
                addFile(zip, hashes, file, prefix + relative.toString().replace('\\', '/'));
            }
        }
    }

    private static void addFile(ZipOutputStream zip, Map<String, String> hashes, Path file, String name)
            throws IOException {
        MessageDigest digest = sha256();
        zip.putNextEntry(new ZipEntry(name));
        try (InputStream in = new DigestInputStream(Files.newInputStream(file), digest)) {
            in.transferTo(zip);
        }
        zip.closeEntry();
        hashes.put(name, HexFormat.of().formatHex(digest.digest()));
    }

    private static void addText(ZipOutputStream zip, Map<String, String> hashes, String name, String text)
            throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
        hashes.put(name, HexFormat.of().formatHex(sha256().digest(bytes)));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void executable(Path file) throws IOException {
        if (Files.exists(file) && !file.toFile().setExecutable(true)) {
            throw new IOException("Nicht ausführbar: " + file);
        }
    }

    private static void deleteTree(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
