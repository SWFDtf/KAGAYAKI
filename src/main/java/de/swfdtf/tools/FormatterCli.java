package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

/**
 * Kommandozeilen-Formatter {@code vjfmt} für {@code .vjava}-Dateien ({@code #5241}).
 *
 * <p>Aufruf: {@code vjfmt [--check] [--diff] [--stdin] [--root <dir>] <pfad>...}. Verzeichnisse werden rekursiv nach
 * {@code .vjava}-Dateien durchsucht. Dateien werden parallel auf einem begrenzten Pool formatiert; die Ausgabe
 * erfolgt in sortierter Pfadreihenfolge. Exit-Codes: {@code 0} ok, {@code 1} unformatierte Dateien bei
 * {@code --check}/{@code --diff}, {@code 2} Nutzungs- oder Verarbeitungsfehler.</p>
 */
public final class FormatterCli {

    /** Exit-Code: alles formatiert bzw. erfolgreich. */
    public static final int EXIT_OK = 0;

    /** Exit-Code: unformatierte Dateien in {@code --check}- oder {@code --diff}-Modus. */
    public static final int EXIT_UNFORMATTED = 1;

    /** Exit-Code: Nutzungs- oder Verarbeitungsfehler. */
    public static final int EXIT_ERROR = 2;

    private static final String EXTENSION = ".vjava";
    private static final long FILE_TIMEOUT_SECONDS = 30L;
    private static final int MAX_WORKERS = 4;

    private FormatterCli() {
    }

    /**
     * Einstiegspunkt der JVM; beendet den Prozess mit dem Exit-Code aus {@link #run}.
     *
     * @param args Kommandozeilenargumente
     */
    public static void main(String[] args) {
        System.exit(run(args, System.in, System.out, System.err));
    }

    /**
     * Führt den Formatter mit den übergebenen Argumenten aus.
     *
     * @param args Argumente (Flags und Pfade)
     * @param in   Standardeingabe für {@code --stdin}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code ({@link #EXIT_OK}, {@link #EXIT_UNFORMATTED} oder {@link #EXIT_ERROR})
     */
    public static int run(String[] args, InputStream in, PrintStream out, PrintStream err) {
        Objects.requireNonNull(args, "args");
        boolean check = false;
        boolean diff = false;
        boolean stdin = false;
        Path root = Path.of("").toAbsolutePath();
        List<Path> inputs = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--check" -> check = true;
                case "--diff" -> diff = true;
                case "--stdin" -> stdin = true;
                case "--root" -> {
                    if (i + 1 >= args.length) {
                        err.println("vjfmt: --root erwartet einen Pfad");
                        return EXIT_ERROR;
                    }
                    root = Path.of(args[++i]).toAbsolutePath().normalize();
                }
                default -> {
                    if (arg.startsWith("--")) {
                        err.println("vjfmt: unbekannte Option " + arg);
                        return EXIT_ERROR;
                    }
                    inputs.add(Path.of(arg));
                }
            }
        }
        try {
            if (stdin) {
                return formatStdin(in, out, root, check || diff);
            }
            if (inputs.isEmpty()) {
                err.println("vjfmt: keine Eingabe. Aufruf: vjfmt [--check] [--diff] [--stdin] "
                        + "[--root <dir>] <pfad>...");
                return EXIT_ERROR;
            }
            List<Path> files = collect(inputs, err);
            if (files == null) {
                return EXIT_ERROR;
            }
            return formatFiles(files, out, err, root, check, diff);
        } catch (IOException e) {
            err.println("vjfmt: " + e.getMessage());
            return EXIT_ERROR;
        }
    }

    private static int formatStdin(InputStream in, PrintStream out, Path root, boolean reportOnly)
            throws IOException {
        String source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        FormatterConfig cfg = FormatterConfig.resolve(root.resolve("stdin" + EXTENSION), root);
        String formatted = VJavaFormatter.format(source, cfg);
        if (reportOnly) {
            if (formatted.equals(source)) {
                return EXIT_OK;
            }
            out.println("<stdin>");
            return EXIT_UNFORMATTED;
        }
        out.print(formatted);
        return EXIT_OK;
    }

    private static List<Path> collect(List<Path> inputs, PrintStream err) throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path input : inputs) {
            if (Files.isDirectory(input)) {
                try (Stream<Path> walk = Files.walk(input)) {
                    walk.filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().endsWith(EXTENSION))
                            .map(Path::toAbsolutePath)
                            .map(Path::normalize)
                            .forEach(files::add);
                }
            } else if (Files.isRegularFile(input)) {
                if (!input.getFileName().toString().endsWith(EXTENSION)) {
                    err.println("vjfmt: keine " + EXTENSION + "-Datei: " + input);
                    return null;
                }
                files.add(input.toAbsolutePath().normalize());
            } else {
                err.println("vjfmt: Pfad nicht gefunden: " + input);
                return null;
            }
        }
        files.sort(null);
        return files.stream().distinct().toList();
    }

    private static int formatFiles(List<Path> files, PrintStream out, PrintStream err, Path root,
            boolean check, boolean diff) {
        List<Outcome> outcomes = process(files, root);
        int exit = EXIT_OK;
        int unformatted = 0;
        for (Outcome o : outcomes) {
            if (o.error() != null) {
                err.println("vjfmt: " + o.path() + ": " + o.error());
                exit = EXIT_ERROR;
                continue;
            }
            if (!o.changed()) {
                continue;
            }
            unformatted++;
            if (diff) {
                printDiff(o, out);
            } else if (check) {
                out.println(o.path());
            }
        }
        if (check || diff) {
            if (unformatted > 0 && exit == EXIT_OK) {
                exit = EXIT_UNFORMATTED;
            }
            if (check && unformatted > 0) {
                out.println(unformatted + " Datei(en) nicht formatiert");
            }
            return exit;
        }
        for (Outcome o : outcomes) {
            if (o.error() == null && o.changed()) {
                try {
                    Files.writeString(o.path(), o.formatted(), StandardCharsets.UTF_8);
                    out.println("formatiert: " + o.path());
                } catch (IOException e) {
                    err.println("vjfmt: " + o.path() + ": " + e.getMessage());
                    exit = EXIT_ERROR;
                }
            }
        }
        return exit;
    }

    private static List<Outcome> process(List<Path> files, Path root) {
        int workers = Math.max(1, Math.min(MAX_WORKERS, Runtime.getRuntime().availableProcessors()));
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (Path file : files) {
                futures.add(pool.submit(() -> formatOne(file, root)));
            }
            List<Outcome> outcomes = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                Path file = files.get(i);
                try {
                    outcomes.add(futures.get(i).get(FILE_TIMEOUT_SECONDS, TimeUnit.SECONDS));
                } catch (TimeoutException e) {
                    futures.get(i).cancel(true);
                    outcomes.add(Outcome.failed(file, "Zeitlimit überschritten"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    outcomes.add(Outcome.failed(file, "unterbrochen"));
                } catch (ExecutionException e) {
                    outcomes.add(Outcome.failed(file, String.valueOf(e.getCause().getMessage())));
                }
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private static Outcome formatOne(Path file, Path root) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            FormatterConfig cfg = FormatterConfig.resolve(file, root);
            String formatted = VJavaFormatter.format(source, cfg);
            return new Outcome(file, source, formatted, !formatted.equals(source), null);
        } catch (IOException | RuntimeException e) {
            return Outcome.failed(file, String.valueOf(e.getMessage()));
        }
    }

    private static void printDiff(Outcome o, PrintStream out) {
        String[] before = o.original().split("\n", -1);
        String[] after = o.formatted().split("\n", -1);
        out.println("--- " + o.path() + " (Original)");
        out.println("+++ " + o.path() + " (formatiert)");
        int max = Math.max(before.length, after.length);
        for (int i = 0; i < max; i++) {
            String a = i < before.length ? before[i] : null;
            String b = i < after.length ? after[i] : null;
            if (a != null && a.equals(b)) {
                continue;
            }
            out.println("@@ Zeile " + (i + 1) + " @@");
            if (a != null) {
                out.println("-" + a);
            }
            if (b != null) {
                out.println("+" + b);
            }
        }
    }

    /**
     * Ergebnis der Verarbeitung einer Datei.
     *
     * @param path      Dateipfad
     * @param original  Ursprünglicher Inhalt
     * @param formatted formatierter Inhalt
     * @param changed   {@code true}, wenn sich der Inhalt unterscheidet
     * @param error     Fehlermeldung oder {@code null}
     */
    private record Outcome(Path path, String original, String formatted, boolean changed, String error) {

        static Outcome failed(Path path, String message) {
            return new Outcome(path, "", "", false, message);
        }
    }
}
