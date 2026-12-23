package de.swfdtf.web.online;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.tools.VJavaLinter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kern des Playgrounds ({@code #3323}, {@code #5362}): prüft ein einzelnes Skript mit dem {@link VJavaLinter} und
 * führt es ohne Oberfläche aus. Reines Java, läuft unverändert auf der JVM und als WebAssembly.
 */
public final class PlaygroundCore {

    /** Dateiname des Skripts im virtuellen Projekt. */
    public static final String SCRIPT = "script.vjava";

    private static final int MAX_STEPS = 500;

    private PlaygroundCore() {
    }

    /**
     * Linter-Diagnosen wie auf dem Desktop, eine je Zeile: {@code SCHWERE|CODE|datei|zeile|meldung}. Das Skript wird
     * dafür als {@value #SCRIPT} in {@code project} abgelegt (im Browser im virtuellen Dateisystem von TeaVM).
     *
     * @param project Projektordner
     * @param source  Skript
     * @return Diagnosen oder Leertext
     */
    public static String lint(Path project, String source) {
        try {
            if (!Files.isDirectory(project)) {
                Files.createDirectories(project);
            }
            Files.write(project.resolve(SCRIPT), source.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        // Wie VJavaLinter.lint(Path), aber ohne dessen Gson-Databinding des Projekt-Deskriptors.
        try {
            return format(VJavaLinter.lint(scan(project, source)).issues());
        } catch (VJavaParseException ex) {
            return format(List.of(new VJavaLinter.LintIssue(VJavaLinter.Severity.ERROR, "PARSE_ERROR",
                    ex.getMessage(), ex.getSourceFile(), ex.getLineNumber())));
        }
    }

    /**
     * Formatiert Diagnosen wie {@link #lint(Path, String)}.
     *
     * @param issues Diagnosen
     * @return Text
     */
    public static String format(List<VJavaLinter.LintIssue> issues) {
        StringBuilder out = new StringBuilder();
        for (VJavaLinter.LintIssue issue : issues) {
            out.append(issue.severity()).append('|').append(issue.code()).append('|').append(issue.sourceFile())
                    .append('|').append(issue.lineNumber()).append('|').append(issue.message()).append('\n');
        }
        return out.toString();
    }

    /**
     * Deterministischer Vorschaulauf: Dialoge werden weitergeschaltet, in Menüs gilt die erste wählbare Option,
     * Eingaben behalten ihren Vorgabewert.
     *
     * @param source Skript
     * @return Protokoll des Laufs
     */
    public static String run(String source) {
        StringBuilder out = new StringBuilder();
        try {
            ScriptRuntime runtime = new ScriptRuntime(scan(Path.of("/playground"), source));
            runtime.start();
            for (int step = 0; step < MAX_STEPS && step(runtime, out); step++) {
                continue;
            }
        } catch (RuntimeException ex) {
            out.append("Fehler: ").append(ex.getMessage()).append('\n');
        }
        return out.toString();
    }

    private static boolean step(ScriptRuntime runtime, StringBuilder out) {
        switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt say = runtime.getActiveDialogue();
                if (say.speakerName() != null) {
                    out.append(say.speakerName()).append(": ");
                }
                out.append(say.interpolatedText()).append('\n');
                runtime.advance();
            }
            case WAITING_MENU -> {
                ScriptRuntime.ChoiceOption choice = runtime.getActiveMenu().options().stream()
                        .filter(o -> o.visible() && o.enabled()).findFirst().orElse(null);
                if (choice == null) {
                    return false;
                }
                out.append("> ").append(choice.text()).append('\n');
                runtime.choose(choice.index());
            }
            case WAITING_INPUT -> runtime.submitInput(runtime.getActiveInput().defaultValue());
            case ENDED -> {
                return false;
            }
            default -> runtime.update(10.0);
        }
        return true;
    }

    private static VJavaAst.ProjectAst scan(Path root, String source) {
        byte[] bytes = source.getBytes(StandardCharsets.UTF_8);
        return ProjectScanner.scan(root, new ResourceProvider() {
            @Override
            public boolean contains(String path) {
                return SCRIPT.equals(path);
            }

            @Override
            public byte[] readBytes(String path) throws IOException {
                if (!contains(path)) {
                    throw new IOException("Fehlt: " + path);
                }
                return bytes.clone();
            }

            @Override
            public List<String> listPaths() {
                return List.of(SCRIPT);
            }

            @Override
            public String getSourceDescription() {
                return "playground";
            }
        });
    }
}
