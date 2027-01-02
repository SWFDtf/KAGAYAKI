package de.swfdtf.tools;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;

/**
 * Erzeugt per {@code jlink} eine minimale Java-Laufzeit für den Language-Server ({@code #5296}).
 *
 * <p>Für fremde Plattformen wird das {@code jmods}-Verzeichnis eines JDK der Zielplattform (gleiche Java-Version)
 * übergeben; ohne Angabe wird die Laufzeit für die Host-Plattform gebaut. Die Engine-Jars liegen nicht in der
 * Laufzeit, sondern werden beim Start per Klassenpfad angegeben.</p>
 */
public final class ServerRuntimeBundler {

    /**
     * Module des Language-Servers: {@code java.base} und {@code java.management} (für den {@code ServerHealthMonitor}).
     * {@code jdk.compiler} wird vom Sprachserver nicht benötigt; dadurch bleibt die gebündelte Laufzeit auch unter
     * Linux deutlich unter 50 MiB.
     */
    public static final List<String> SERVER_MODULES = List.of("java.base", "java.management");

    /**
     * Fertige Laufzeit.
     *
     * @param home      Wurzel der Laufzeit
     * @param java      Startprogramm
     * @param sizeBytes Größe aller Dateien
     */
    public record ServerRuntime(Path home, Path java, long sizeBytes) {
    }

    private ServerRuntimeBundler() {
    }

    /**
     * Baut die Laufzeit mit {@link #SERVER_MODULES} für die Host-Plattform.
     *
     * @param output noch nicht vorhandenes Zielverzeichnis
     * @return Laufzeit
     * @throws IOException wenn {@code jlink} fehlt oder fehlschlägt
     */
    public static ServerRuntime bundle(Path output) throws IOException {
        return bundle(output, null);
    }

    /**
     * Baut die Laufzeit mit {@link #SERVER_MODULES}.
     *
     * @param output      noch nicht vorhandenes Zielverzeichnis
     * @param targetJmods {@code jmods} der Zielplattform oder {@code null} für den Host
     * @return Laufzeit
     * @throws IOException wenn {@code jlink} fehlt oder fehlschlägt
     */
    public static ServerRuntime bundle(Path output, Path targetJmods) throws IOException {
        Objects.requireNonNull(output, "output");
        ToolProvider jlink = ToolProvider.findFirst("jlink")
                .orElseThrow(() -> new IOException("jlink fehlt: ein JDK wird benötigt"));
        StringWriter log = new StringWriter();
        PrintWriter out = new PrintWriter(log);
        int code = jlink.run(out, out, arguments(output, targetJmods).toArray(String[]::new));
        if (code != 0) {
            throw new IOException("jlink fehlgeschlagen (" + code + "): " + log);
        }
        boolean windows = Files.exists(output.resolve("bin/java.exe"));
        try (Stream<Path> files = Files.walk(output)) {
            long size = files.filter(Files::isRegularFile).mapToLong(p -> p.toFile().length()).sum();
            return new ServerRuntime(output, output.resolve(windows ? "bin/java.exe" : "bin/java"), size);
        }
    }

    /**
     * Liefert die {@code jlink}-Argumente.
     *
     * @param output      Zielverzeichnis
     * @param targetJmods {@code jmods} der Zielplattform oder {@code null}
     * @return Argumentliste
     */
    static List<String> arguments(Path output, Path targetJmods) {
        List<String> args = new ArrayList<>(List.of("--add-modules", String.join(",", SERVER_MODULES),
                "--strip-debug", "--no-header-files", "--no-man-pages", "--compress=zip-9",
                "--output", output.toString()));
        if (targetJmods != null) {
            args.add("--module-path");
            args.add(targetJmods.toString());
        }
        return args;
    }
}
