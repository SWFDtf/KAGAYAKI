package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Testhilfe: übersetzt C-Quelltext mit dem System-C-Compiler ({@code cc}) zu einer echten nativen Bibliothek, die
 * per FFM geladen wird — die „Mock-Bibliothek“ für Store-SDK-Tests. Ohne Compiler liefert {@link #compile} {@code null}
 * und die Tests werden per {@code Assumptions} übersprungen.
 */
final class NativeMockLibrary {

    private NativeMockLibrary() {
    }

    /**
     * Ob ein C-Compiler und FFM verfügbar sind.
     *
     * @return {@code true}, wenn {@link #compile} funktionieren kann
     */
    static boolean available() {
        if (!ForeignFunctions.isAvailable()) {
            return false;
        }
        try {
            Process p = new ProcessBuilder("cc", "--version").redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            return p.waitFor(30, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * Übersetzt Quelltext zu einer Shared Library.
     *
     * @param dir    leeres Arbeitsverzeichnis
     * @param name   Basisname
     * @param source C-Quelltext
     * @param flags  zusätzliche Compiler-Flags (z. B. {@code -DFAIL_INIT})
     * @return Pfad der Bibliothek
     * @throws IOException          bei Dateifehlern oder wenn die Übersetzung scheitert
     * @throws InterruptedException wenn unterbrochen
     */
    static Path compile(Path dir, String name, String source, String... flags)
            throws IOException, InterruptedException {
        Path c = dir.resolve(name + ".c");
        Files.writeString(c, source, StandardCharsets.UTF_8);
        boolean mac = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("mac");
        Path out = dir.resolve("lib" + name + (mac ? ".dylib" : ".so"));
        List<String> command = new ArrayList<>(List.of("cc", "-shared", "-fPIC", "-O0"));
        command.addAll(List.of(flags));
        command.addAll(List.of("-o", out.toString(), c.toString()));
        Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
        String log = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!p.waitFor(60, TimeUnit.SECONDS) || p.exitValue() != 0) {
            throw new IOException("Mock-Bibliothek nicht übersetzbar: " + log);
        }
        return out;
    }

    /**
     * Ruft eine parameterlose {@code int}-Funktion der Bibliothek auf (Steuer-/Zähler-Exporte der Mocks).
     *
     * @param library Pfad der Bibliothek
     * @param symbol  Symbolname
     * @return Rückgabewert
     */
    static int callInt(Path library, String symbol) {
        FfmLibrary lib = FfmLibrary.open(List.of(library.toString())).orElseThrow();
        return (Integer) FfmLibrary.invoke(lib.bind(symbol, ForeignFunctions.layout("int")));
    }

    /**
     * Ruft eine {@code void}-Funktion mit einem {@code int}-Argument auf.
     *
     * @param library Pfad der Bibliothek
     * @param symbol  Symbolname
     * @param value   Argument
     */
    static void callVoid(Path library, String symbol, int value) {
        FfmLibrary lib = FfmLibrary.open(List.of(library.toString())).orElseThrow();
        FfmLibrary.invoke(lib.bind(symbol, null, ForeignFunctions.layout("int")), value);
    }
}
