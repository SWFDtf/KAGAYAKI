package de.swfdtf.tools;

import de.swfdtf.parser.VJavaDocExamples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * CLI {@code vdoc-test} ({@code #1164}): prüft alle {@code ///}-Beispiele der {@code .vjava}-Dateien unter einem
 * Verzeichnis und meldet jedes fehlgeschlagene Beispiel als {@code <Datei>:<Zeile>: vdoc-test: <Grund>}.
 */
public final class VdocTestCli {

    private static final String BUILD_DIR = "build";

    private VdocTestCli() {
    }

    /**
     * Führt alle Beispiele unter {@code root} aus.
     *
     * @param root Wurzelverzeichnis
     * @param out  Ausgabe für Fehlermeldungen und Zusammenfassung
     * @return {@code 0}, wenn alle Beispiele bestehen, sonst {@code 1}
     * @throws IOException wenn Dateien nicht gelesen werden können
     */
    public static int run(Path root, PrintStream out) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava"))
                    .filter(Files::isRegularFile)
                    .filter(p -> !root.relativize(p).iterator().next().toString().equals(BUILD_DIR))
                    .sorted()
                    .toList();
        }
        int examples = 0;
        int failures = 0;
        for (Path file : files) {
            String name = root.relativize(file).toString();
            String source = Files.readString(file, StandardCharsets.UTF_8);
            for (VJavaDocExamples.Example example : VJavaDocExamples.extract(name, source)) {
                examples++;
                Optional<String> problem = VJavaDocExamples.check(example);
                if (problem.isPresent()) {
                    failures++;
                    out.println(name + ":" + example.line() + ": vdoc-test: " + problem.get());
                }
            }
        }
        out.println("vdoc-test: " + examples + " Beispiele, " + failures + " fehlgeschlagen");
        return failures == 0 ? 0 : 1;
    }

    /**
     * Einstiegspunkt: {@code vdoc-test [Verzeichnis]}, Standard ist das aktuelle Verzeichnis.
     *
     * @param args optionales Wurzelverzeichnis
     * @throws IOException wenn Dateien nicht gelesen werden können
     */
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        System.exit(run(root, System.out));
    }
}
