package de.swfdtf.tools;

import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportResult;
import de.swfdtf.assets.ImportSettings;
import de.swfdtf.assets.MissingReferenceScanner;
import de.swfdtf.assets.ReferenceCheckedImporter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Headless-Import für CI-Pipelines ({@code #5646}): {@code import --all [--fail-on-warning] [--project <dir>]}.
 *
 * <p>Der Lauf importiert jede Quelldatei (PNG, glTF) vollständig über {@link AssetImporter#execute}, ohne Studio
 * und ohne Schreibzugriffe auf Datenbank oder Sidecars. Exitcode {@code 0} bei Erfolg, {@code 1} bei mindestens
 * einem Importfehler oder (mit {@code --fail-on-warning}) bei einer Warnung, {@code 2} bei Aufrufsfehlern. Fehler
 * und Warnungen werden zeilenweise nach {@code err} geschrieben; jede Datei geht mit Dauer und Artefaktgröße in ein
 * {@link ImportProtocolModel}. Quellen über {@link #MAX_SOURCE_BYTES} werden abgelehnt.</p>
 */
public final class AssetImportCli {

    /** Aufrufhilfe. */
    public static final String USAGE = "Usage: import --all [--fail-on-warning] [--project <dir>]";

    /** Obergrenze je Quelldatei in Bytes (Schutz vor übergroßen Eingaben). */
    public static final long MAX_SOURCE_BYTES = 64L * 1024 * 1024;

    private static final Map<String, String> IMPORTER_BY_EXTENSION = Map.of(
            "png", PngAssetImporter.ID,
            "gltf", GltfAssetImporter.ID);

    private AssetImportCli() {
    }

    /**
     * Ergebnis eines Imports über alle Quellen.
     *
     * @param exitCode Exitcode nach den CLI-Regeln
     * @param assets Anzahl der Quelldateien
     * @param errors Anzahl der Importfehler
     * @param warnings Anzahl der Warnungen
     * @param protocol Protokoll je Datei
     */
    public record Outcome(int exitCode, int assets, int errors, int warnings, ImportProtocolModel protocol) {

        /** Prüft Invarianten. */
        public Outcome {
            Objects.requireNonNull(protocol, "protocol");
        }
    }

    /**
     * Führt den CLI-Befehl aus.
     *
     * @param args Argumente nach dem Befehlswort {@code import}
     * @param out Standardausgabe
     * @param err Fehlerausgabe
     * @return Exitcode
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(err, "err");
        boolean all = false;
        boolean failOnWarning = false;
        Path project = Path.of("").toAbsolutePath().normalize();
        for (int i = 0; args != null && i < args.length; i++) {
            String arg = args[i];
            if ("--all".equals(arg)) {
                all = true;
            } else if ("--fail-on-warning".equals(arg)) {
                failOnWarning = true;
            } else if ("--project".equals(arg) && i + 1 < args.length) {
                project = Path.of(args[++i]).toAbsolutePath().normalize();
            } else {
                err.println("Unbekannte oder unvollständige Option: " + arg);
                err.println(USAGE);
                return 2;
            }
        }
        if (!all) {
            err.println(USAGE);
            return 2;
        }
        try {
            return importAll(project, failOnWarning, out, err).exitCode();
        } catch (IOException ex) {
            err.println("Import fehlgeschlagen: " + ex.getMessage());
            return 1;
        }
    }

    /**
     * Importiert alle unterstützten Quelldateien eines Projekts.
     *
     * @param project Projektwurzel
     * @param failOnWarning {@code true}, damit Warnungen den Lauf scheitern lassen
     * @param out Standardausgabe
     * @param err Fehlerausgabe
     * @return Ergebnis mit Exitcode und Protokoll
     * @throws IOException wenn das Projektverzeichnis nicht gelesen werden kann
     */
    public static Outcome importAll(Path project, boolean failOnWarning, PrintStream out, PrintStream err)
            throws IOException {
        Objects.requireNonNull(project, "project");
        if (!Files.isDirectory(project)) {
            err.println("Projektverzeichnis nicht gefunden: " + project);
            return new Outcome(1, 0, 1, 0, new ImportProtocolModel());
        }
        List<Path> files = discover(project);
        ImportProtocolModel protocol = new ImportProtocolModel();
        int errors = 0;
        int warnings = 0;
        for (Path file : files) {
            String relative = project.relativize(file).toString().replace('\\', '/');
            long started = System.nanoTime();
            try {
                ImportOutput output = importFile(project, file, relative);
                long duration = System.nanoTime() - started;
                protocol.record(new ImportProtocolModel.Entry(relative, output.importerId(), duration,
                        output.artifactBytes(), output.warnings(), List.of()));
                warnings += output.warnings().size();
                output.warnings().forEach(line -> err.println("[WARN] " + relative + ": " + line));
                out.println("OK " + relative + " (" + output.importerId() + ")");
            } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
                long duration = System.nanoTime() - started;
                String message = Objects.requireNonNullElse(ex.getMessage(), ex.getClass().getSimpleName());
                protocol.record(new ImportProtocolModel.Entry(relative, "", duration, 0, List.of(),
                        List.of(message)));
                errors++;
                err.println("[ERROR] " + relative + ": " + message);
            }
        }
        out.println("Import result: assets=" + files.size() + ", errors=" + errors + ", warnings=" + warnings);
        int exitCode = errors > 0 || (failOnWarning && warnings > 0) ? 1 : 0;
        return new Outcome(exitCode, files.size(), errors, warnings, protocol);
    }

    private static ImportOutput importFile(Path project, Path file, String relative) throws IOException {
        if (Files.size(file) > MAX_SOURCE_BYTES) {
            throw new IllegalArgumentException("Quelle größer als " + MAX_SOURCE_BYTES + " Bytes");
        }
        String extension = extensionOf(file);
        byte[] bytes = Files.readAllBytes(file);
        AssetImporter importer = importerFor(extension, project);
        ImportSettings settings = ImportSettings.EMPTY.with(ReferenceCheckedImporter.KEY_SOURCE, relative);
        ImportResult result = AssetImporter.execute(importer, syntheticGuid(relative), bytes, settings);
        List<String> warnings = new ArrayList<>();
        byte[] warningText = result.artifact(ReferenceCheckedImporter.ARTIFACT);
        if (warningText != null) {
            for (String line : new String(warningText, StandardCharsets.UTF_8).split("\n")) {
                if (!line.isBlank()) {
                    warnings.add(line);
                }
            }
        }
        long artifactBytes = result.artifacts().values().stream().mapToLong(data -> data.length).sum();
        return new ImportOutput(importer.id(), artifactBytes, List.copyOf(warnings));
    }

    private static AssetImporter importerFor(String extension, Path project) {
        return switch (extension) {
            case "png" -> new PngAssetImporter();
            case "gltf" -> new ReferenceCheckedImporter(new GltfAssetImporter(),
                    ReferenceCheckedImporter.Kind.GLTF, MissingReferenceScanner.FileAccess.of(project));
            default -> throw new IllegalArgumentException("Kein Importer für Endung '" + extension + "'");
        };
    }

    /**
     * Liefert eine stabile, aus dem relativen Pfad abgeleitete GUID für Protokoll und Kontext.
     *
     * @param relative relativer Pfad mit Schrägstrichen
     * @return GUID
     */
    static AssetGuid syntheticGuid(String relative) {
        return new AssetGuid(UUID.nameUUIDFromBytes(relative.getBytes(StandardCharsets.UTF_8)));
    }

    private static List<Path> discover(Path project) throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(project)) {
            walk.filter(Files::isRegularFile)
                    .filter(path -> !isExcluded(project.relativize(path)))
                    .filter(path -> IMPORTER_BY_EXTENSION.containsKey(extensionOf(path)))
                    .sorted()
                    .forEach(files::add);
        }
        return files;
    }

    private static boolean isExcluded(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || "build".equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1);
    }

    /**
     * Ergebnis eines einzelnen Dateiimports.
     *
     * @param importerId Importer-ID
     * @param artifactBytes Summe der Artefaktgrößen
     * @param warnings Warnzeilen
     */
    private record ImportOutput(String importerId, long artifactBytes, List<String> warnings) {
    }
}
