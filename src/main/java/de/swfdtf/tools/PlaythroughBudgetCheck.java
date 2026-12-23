package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Performance-Budget-Gatekeeper ({@code #1326}): spielt das Projekt automatisch durch und prüft gegen
 * {@code perf-budget.json} ({@code maxFrameMillisP99}, {@code maxDrawCalls}, {@code maxVramBytes}).
 *
 * <p>Ohne GPU sind die Messgrößen: Frame-Zeit = Dauer eines Laufzeitschritts, Draw-Calls = sichtbare
 * Szenenknoten sichtbarer Ebenen plus Dialog- bzw. Menübox (deterministisch), VRAM = Summe
 * {@code Breite × Höhe × 4} aller PNG-Dateien des Projekts.</p>
 */
public final class PlaythroughBudgetCheck {

    /** Dateiname des Budgets. */
    public static final String FILE_NAME = "perf-budget.json";

    private static final int MAX_STEPS = 5000;

    /**
     * Budget; {@link Double#MAX_VALUE} bzw. {@link Long#MAX_VALUE} bedeutet unbegrenzt.
     *
     * @param maxFrameMillisP99 Frame-Zeit p99 in Millisekunden
     * @param maxDrawCalls      Draw-Calls je Frame
     * @param maxVramBytes      VRAM in Bytes
     */
    public record Budget(double maxFrameMillisP99, long maxDrawCalls, long maxVramBytes) {
    }

    /**
     * Messung.
     *
     * @param frameMillisP99 p99 der Frame-Zeit
     * @param maxDrawCalls   Maximum der Draw-Calls
     * @param vramBytes      geschätzter VRAM
     * @param frames         Anzahl Messpunkte
     */
    public record Measured(double frameMillisP99, long maxDrawCalls, long vramBytes, int frames) {
    }

    /**
     * Ergebnis.
     *
     * @param measured   Messung
     * @param violations Verstöße; leer = bestanden
     */
    public record Result(Measured measured, List<String> violations) {

        /**
         * Meldet, ob alle Budgets eingehalten sind.
         *
         * @return {@code true} ohne Verstoß
         */
        public boolean passed() {
            return violations.isEmpty();
        }
    }

    private PlaythroughBudgetCheck() {
    }

    /**
     * Liest ein Budget.
     *
     * @param json Text der Datei
     * @return Budget
     * @throws IllegalArgumentException bei ungültigem JSON
     */
    public static Budget parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            return new Budget(
                    o.has("maxFrameMillisP99") ? o.get("maxFrameMillisP99").getAsDouble() : Double.MAX_VALUE,
                    o.has("maxDrawCalls") ? o.get("maxDrawCalls").getAsLong() : Long.MAX_VALUE,
                    o.has("maxVramBytes") ? o.get("maxVramBytes").getAsLong() : Long.MAX_VALUE);
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException
                 | NumberFormatException ex) {
            throw new IllegalArgumentException(FILE_NAME + " ungültig: " + ex.getMessage(), ex);
        }
    }

    /**
     * Spielt das Projekt durch (bei Menüs immer die erste wählbare Option) und bewertet es.
     *
     * @param projectDir Projektordner mit {@value #FILE_NAME}
     * @return Ergebnis
     * @throws IOException wenn Budget oder Projekt nicht lesbar sind
     */
    public static Result check(Path projectDir) throws IOException {
        Budget budget = parse(Files.readString(projectDir.resolve(FILE_NAME), StandardCharsets.UTF_8));
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(projectDir).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(projectDir), engine);
        List<Double> times = new ArrayList<>();
        long draws = 0;
        long start = System.nanoTime();
        runtime.start();
        for (int step = 0; step < MAX_STEPS; step++) {
            times.add((System.nanoTime() - start) / 1e6);
            draws = Math.max(draws, drawCalls(runtime));
            if (runtime.getStatus() == ScriptRuntime.Status.ENDED) {
                break;
            }
            start = System.nanoTime();
            if (!step(runtime)) {
                break;
            }
        }
        times.sort(null);
        double p99 = times.get(Math.max(0, (int) Math.ceil(times.size() * 0.99) - 1));
        return evaluate(budget, new Measured(p99, draws, vram(projectDir), times.size()),
                runtime.getStatus() == ScriptRuntime.Status.ENDED);
    }

    /**
     * Vergleicht eine Messung mit dem Budget.
     *
     * @param budget   Budget
     * @param measured Messung
     * @param complete ob der Durchlauf das Ende erreichte
     * @return Ergebnis
     */
    public static Result evaluate(Budget budget, Measured measured, boolean complete) {
        List<String> violations = new ArrayList<>();
        if (!complete) {
            violations.add("Playthrough erreichte das Ende nicht");
        }
        if (measured.frameMillisP99() > budget.maxFrameMillisP99()) {
            violations.add(String.format(Locale.ROOT, "Frame-Zeit p99 %.2f ms > %.2f ms",
                    measured.frameMillisP99(), budget.maxFrameMillisP99()));
        }
        if (measured.maxDrawCalls() > budget.maxDrawCalls()) {
            violations.add("Draw-Calls " + measured.maxDrawCalls() + " > " + budget.maxDrawCalls());
        }
        if (measured.vramBytes() > budget.maxVramBytes()) {
            violations.add("VRAM " + measured.vramBytes() + " B > " + budget.maxVramBytes() + " B");
        }
        return new Result(measured, List.copyOf(violations));
    }

    /**
     * CLI: Exit-Code 0 = bestanden, 1 = Budget verletzt, 2 = Fehler.
     *
     * @param projectDir Projektordner
     * @param out        Ausgabe
     * @param err        Fehlerausgabe
     * @return Exit-Code
     */
    public static int run(Path projectDir, PrintStream out, PrintStream err) {
        try {
            Result result = check(projectDir);
            result.violations().forEach(out::println);
            out.println(result.passed() ? "Performance-Budget eingehalten" : "Performance-Budget verletzt");
            return result.passed() ? 0 : 1;
        } catch (IOException | RuntimeException ex) {
            err.println("Performance-Budget: " + ex.getMessage());
            return 2;
        }
    }

    private static boolean step(ScriptRuntime runtime) {
        switch (runtime.getStatus()) {
            case WAITING_MENU -> {
                var option = runtime.getActiveMenu().options().stream()
                        .filter(o -> o.visible() && o.enabled()).findFirst();
                if (option.isEmpty()) {
                    return false;
                }
                runtime.choose(option.get().index());
            }
            case WAITING_INPUT -> runtime.submitInput("Player");
            case PAUSING -> runtime.update(runtime.getPauseRemainingSeconds() + 0.01);
            default -> runtime.advance();
        }
        return true;
    }

    private static long drawCalls(ScriptRuntime runtime) {
        long count = 0;
        for (SceneLayer layer : runtime.getSceneController().getSceneGraph().getLayersSorted()) {
            if (layer.isVisible()) {
                count += layer.getNodes().stream().filter(node -> node.isVisible()).count();
            }
        }
        ScriptRuntime.Status status = runtime.getStatus();
        boolean box = status == ScriptRuntime.Status.WAITING_DIALOGUE || status == ScriptRuntime.Status.WAITING_MENU;
        return box ? count + 1 : count;
    }

    private static long vram(Path projectDir) throws IOException {
        long total = 0;
        try (Stream<Path> files = Files.walk(projectDir)) {
            for (Path file : files.filter(p -> p.toString().toLowerCase(Locale.ROOT).endsWith(".png")).toList()) {
                try (InputStream in = Files.newInputStream(file)) {
                    byte[] head = in.readNBytes(24);
                    if (head.length == 24) {
                        total += 4L * readInt(head, 16) * readInt(head, 20);
                    }
                }
            }
        }
        return total;
    }

    private static int readInt(byte[] data, int at) {
        return java.nio.ByteBuffer.wrap(data, at, 4).getInt();
    }
}
