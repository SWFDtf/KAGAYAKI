package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Vergleichs-Benchmark für äquivalente Skripte in vJava, Ren'Py und Ink ({@code #5390}).
 *
 * <p>Erzeugt deterministisch dieselbe Geschichte in allen drei Sprachen, misst für vJava Kompilier- und Laufzeit
 * in-process (best-of-N) und startet Ren'Py ({@code KAGAYAKI_RENPY}: Pfad zu {@code renpy.sh}) bzw. inklecate
 * ({@code KAGAYAKI_INKLECATE}) nur, wenn sie konfiguriert sind; gemessen wird dort die Kompilierzeit des
 * Prozesses inklusive Programmstart. Fehlt ein Werkzeug, steht das so im Bericht. Gradle-Task:
 * {@code compilerShootout}. Bis auf den Abschnitt {@value #TIMINGS} ist der Bericht bei gleichen Eingaben
 * byte-gleich.</p>
 */
public final class CompilerShootout {

    /** Überschrift des nicht deterministischen Abschnitts. */
    public static final String TIMINGS = "## Messwerte";

    private static final int SCENES = 200;
    private static final int LINES = 10;
    private static final int RUNS = 5;
    private static final long TIMEOUT_SECONDS = 120L;

    /**
     * Die erzeugte Geschichte in drei Sprachen.
     *
     * @param vjava     vJava-Quelltext
     * @param renpy     Ren'Py-Quelltext
     * @param ink       Ink-Quelltext
     * @param dialogues Anzahl Dialogzeilen eines Durchlaufs (immer erste Menüoption)
     */
    public record Corpus(String vjava, String renpy, String ink, int dialogues) {
    }

    private CompilerShootout() {
    }

    /**
     * Erzeugt die äquivalenten Skripte.
     *
     * @param scenes Anzahl Szenen
     * @param lines  Dialogzeilen je Szene
     * @return Skripte
     */
    public static Corpus corpus(int scenes, int lines) {
        StringBuilder v = new StringBuilder("default score = 0\n\nlabel start:\n    jump scene_0\n");
        StringBuilder r = new StringBuilder("default score = 0\n\nlabel start:\n    jump scene_0\n");
        StringBuilder k = new StringBuilder("VAR score = 0\n-> scene_0\n");
        for (int s = 0; s < scenes; s++) {
            String next = s + 1 < scenes ? "scene_" + (s + 1) : "finale";
            v.append("\nlabel scene_").append(s).append(":\n");
            r.append("\nlabel scene_").append(s).append(":\n");
            k.append("\n=== scene_").append(s).append(" ===\n");
            for (int l = 0; l < lines; l++) {
                String text = "Scene " + s + " line " + l + ".";
                v.append("    \"").append(text).append("\"\n");
                r.append("    \"").append(text).append("\"\n");
                k.append(text).append('\n');
            }
            v.append("    menu:\n        \"Left\":\n            $ score += 1\n        \"Right\":\n")
                    .append("            $ score += 2\n    jump ").append(next).append('\n');
            r.append("    menu:\n        \"Left\":\n            $ score += 1\n        \"Right\":\n")
                    .append("            $ score += 2\n    jump ").append(next).append('\n');
            k.append("+ [Left]\n    ~ score += 1\n+ [Right]\n    ~ score += 2\n- -> ").append(next).append('\n');
        }
        v.append("\nlabel finale:\n    \"End.\"\n    return\n");
        r.append("\nlabel finale:\n    \"End.\"\n    return\n");
        k.append("\n=== finale ===\nEnd.\n-> END\n");
        return new Corpus(v.toString(), r.toString(), k.toString(), scenes * lines + 1);
    }

    /**
     * Führt die Messung aus und schreibt {@code report.md} nach {@code out}.
     *
     * @param out       Ausgabeverzeichnis
     * @param scenes    Anzahl Szenen
     * @param lines     Zeilen je Szene
     * @param renpy     Pfad zu {@code renpy.sh} oder {@code null}
     * @param inklecate Pfad zu inklecate oder {@code null}
     * @return Berichtsdatei
     * @throws IOException bei Schreibfehlern
     */
    public static Path run(Path out, int scenes, int lines, String renpy, String inklecate) throws IOException {
        Corpus corpus = corpus(scenes, lines);
        Path work = out.resolve("work").toAbsolutePath();
        Path vjavaDir = Files.createDirectories(work.resolve("vjava"));
        Path renpyDir = Files.createDirectories(work.resolve("renpy").resolve("game"));
        Path inkDir = Files.createDirectories(work.resolve("ink"));
        Files.writeString(vjavaDir.resolve("main.vjava"), corpus.vjava(), StandardCharsets.UTF_8);
        Files.writeString(renpyDir.resolve("script.rpy"), corpus.renpy(), StandardCharsets.UTF_8);
        Files.writeString(inkDir.resolve("story.ink"), corpus.ink(), StandardCharsets.UTF_8);

        long compile = Long.MAX_VALUE;
        long execute = Long.MAX_VALUE;
        for (int i = 0; i < RUNS; i++) {
            long t0 = System.nanoTime();
            VJavaAst.ProjectAst project = ProjectScanner.scan(vjavaDir);
            EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(vjavaDir).headless(true).build());
            engine.getLogger().setConsoleOutputEnabled(false);
            ScriptRuntime runtime = new ScriptRuntime(project, engine);
            runtime.compile();
            long t1 = System.nanoTime();
            int dialogues = play(runtime);
            long t2 = System.nanoTime();
            if (dialogues != corpus.dialogues()) {
                throw new IllegalStateException("vJava-Lauf zeigt " + dialogues + " statt " + corpus.dialogues());
            }
            compile = Math.min(compile, t1 - t0);
            execute = Math.min(execute, t2 - t1);
        }

        StringBuilder report = new StringBuilder("# Compiler-Vergleich: vJava, Ren'Py, Ink\n\n## Eingaben\n\n")
                .append("Szenen: ").append(scenes).append(", Zeilen je Szene: ").append(lines)
                .append(", Dialoge je Durchlauf: ").append(corpus.dialogues()).append(", best-of-").append(RUNS)
                .append("\n\n| Skript | Bytes | SHA-256 |\n| :--- | ---: | :--- |\n");
        row(report, "vJava", corpus.vjava());
        row(report, "Ren'Py", corpus.renpy());
        row(report, "Ink", corpus.ink());
        report.append('\n').append(TIMINGS).append("\n\n| System | Kompilieren | Durchlauf |\n| :--- | ---: | ---: |\n")
                .append("| vJava (in-process) | ").append(millis(compile)).append(" | ").append(millis(execute))
                .append(" |\n| Ren'Py | ")
                .append(external(renpy, work, List.of(work.resolve("renpy").toString(), "compile")))
                .append(" | nicht gemessen |\n| Ink (inklecate) | ")
                .append(external(inklecate, work, List.of("-o", inkDir.resolve("story.json").toString(),
                        inkDir.resolve("story.ink").toString())))
                .append(" | nicht gemessen |\n");
        Path file = out.resolve("report.md");
        Files.writeString(file, report.toString(), StandardCharsets.UTF_8);
        return file;
    }

    private static int play(ScriptRuntime runtime) {
        runtime.start();
        int dialogues = 0;
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED) {
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                dialogues++;
                runtime.advance();
            } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(0);
            } else {
                throw new IllegalStateException("Unerwarteter Status " + runtime.getStatus());
            }
        }
        return dialogues;
    }

    private static String external(String tool, Path work, List<String> args) throws IOException {
        if (tool == null || tool.isBlank()) {
            return "nicht verfügbar (nicht konfiguriert)";
        }
        List<String> command = new ArrayList<>();
        command.add(tool);
        command.addAll(args);
        File log = work.resolve("external.log").toFile();
        long start = System.nanoTime();
        Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log).start();
        try {
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "Zeitlimit überschritten";
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return "unterbrochen";
        }
        return process.exitValue() == 0 ? millis(System.nanoTime() - start)
                : "Fehler (Exit " + process.exitValue() + ")";
    }

    private static void row(StringBuilder report, String name, String source) {
        byte[] bytes = source.getBytes(StandardCharsets.UTF_8);
        try {
            report.append("| ").append(name).append(" | ").append(bytes.length).append(" | ")
                    .append(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))
                    .append(" |\n");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String millis(long nanos) {
        return String.format(Locale.ROOT, "%.3f ms", nanos / 1_000_000.0);
    }

    /**
     * Einstiegspunkt des Gradle-Tasks.
     *
     * @param args Ausgabeverzeichnis
     * @throws IOException bei Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "build/reports/shootout");
        Path report = run(out, SCENES, LINES, System.getenv("KAGAYAKI_RENPY"),
                System.getenv("KAGAYAKI_INKLECATE"));
        System.out.println("Bericht: " + report.toAbsolutePath());
    }
}
