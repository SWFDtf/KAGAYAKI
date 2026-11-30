package de.swfdtf.tools;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Strikte, mehrstufige Vorlagen-Validierung ({@code #3027}). Jede Vorlage durchläuft in fester Reihenfolge
 * {@link Stage#MANIFEST} (Manifest v2), {@link Stage#LINT} ({@link VJavaLinter}, 0 Fehler und 0 Warnungen),
 * {@link Stage#ASSET_BUDGET}, {@link Stage#PLAYTHROUGH} (zwei {@link TemplateBotRunner}-Läufe mit identischer
 * Prüfsumme, ohne Laufzeitfehler), {@link Stage#VPAK_ROUNDTRIP} (Projektdeskriptor und alle {@code .vjava}-Skripte
 * bytegleich) und {@link Stage#SAVE_LOAD}. Die erste
 * fehlschlagende Stufe beendet die Prüfung der Vorlage und wird exakt gemeldet.
 *
 * <p>CLI ({@code ./gradlew validateAllTemplates}): {@code [--official] [vorlagen-verzeichnis ...]}; Exit-Code
 * {@code 0} = alle bestanden, {@code 2} = mindestens eine Vorlage fehlerhaft, {@code 1} = Bedienfehler.</p>
 */
public final class TemplateValidationGate {

    /** Exit-Code bei fehlerhafter Vorlage. */
    public static final int EXIT_TEMPLATE_DEFECT = 2;
    /** Exit-Code bei Bedien- oder I/O-Fehler. */
    public static final int EXIT_USAGE = 1;
    /** Bot-Ticks im Gate (überschreibt größere Profile, damit der CI-Lauf kurz bleibt). */
    public static final int GATE_TICKS = 1_200;

    /** Prüfstufen in Ausführungsreihenfolge. */
    public enum Stage {
        /** Manifest-v2-Schema. */
        MANIFEST,
        /** Statische Skriptprüfung. */
        LINT,
        /** Asset-Budgets laut Manifest. */
        ASSET_BUDGET,
        /** Deterministischer Headless-Playthrough. */
        PLAYTHROUGH,
        /** {@code .vpak}-Pack/Entpack-Roundtrip. */
        VPAK_ROUNDTRIP,
        /** Save/Load-Invariante des Playthrough-Endzustands. */
        SAVE_LOAD
    }

    /**
     * Ergebnis einer Stufe.
     *
     * @param stage   Stufe
     * @param passed  bestanden
     * @param message Detailmeldung
     */
    public record StageOutcome(Stage stage, boolean passed, String message) {
    }

    /**
     * Gesamtergebnis einer Vorlage.
     *
     * @param template    Vorlagen-Verzeichnis
     * @param outcomes    ausgeführte Stufen (bis einschließlich der ersten fehlgeschlagenen)
     * @param failedStage erste fehlgeschlagene Stufe oder leer
     */
    public record GateResult(Path template, List<StageOutcome> outcomes, Optional<Stage> failedStage) {

        /** Kopiert die Stufenliste. */
        public GateResult {
            outcomes = List.copyOf(outcomes);
        }

        /**
         * Gibt an, ob alle Stufen bestanden wurden.
         *
         * @return {@code true} ohne Fehlschlag
         */
        public boolean passed() {
            return failedStage.isEmpty();
        }
    }

    private final TemplateBotRunner botRunner = new TemplateBotRunner();

    /** Erzeugt ein Gate. */
    public TemplateValidationGate() {
    }

    /**
     * Prüft eine Vorlage über alle Stufen.
     *
     * @param templateDir Vorlagen-Wurzel (mit {@code template.vjava.json})
     * @return Ergebnis
     */
    public GateResult validate(Path templateDir) {
        List<StageOutcome> outcomes = new ArrayList<>();
        Path dir = templateDir.toAbsolutePath().normalize();

        TemplateManifestValidator.Result manifestResult =
                TemplateManifestValidator.validate(dir.resolve(TemplateManifest.FILE_NAME));
        if (!record(outcomes, Stage.MANIFEST, manifestResult.valid(), manifestResult.valid() ? "Manifest v2 gültig"
                : manifestResult.diagnostics().stream().map(d -> d.code() + " " + d.field() + ": " + d.message())
                .toList().toString())) {
            return finish(dir, outcomes);
        }
        TemplateManifest manifest = manifestResult.manifest().orElseThrow();

        VJavaLinter.LintReport lint = VJavaLinter.lint(dir);
        if (!record(outcomes, Stage.LINT, lint.isClean(), lint.isClean() ? "0 Fehler, 0 Warnungen"
                : lint.issues().stream().map(i -> i.severity() + " " + i.code() + " " + i.message()
                        + " (" + i.sourceFile() + ":" + i.lineNumber() + ")").toList().toString())) {
            return finish(dir, outcomes);
        }

        String budgetProblem = checkBudget(dir, manifest.assetBudgets());
        if (!record(outcomes, Stage.ASSET_BUDGET, budgetProblem == null,
                budgetProblem == null ? "innerhalb der Budgets" : budgetProblem)) {
            return finish(dir, outcomes);
        }

        int ticks = Math.min(GATE_TICKS, manifest.bot().ticks());
        TemplateBotRunner.BotRun run = botRunner.run(dir, manifest, manifest.bot().seed(), ticks);
        TemplateBotRunner.BotRun replay = botRunner.run(dir, manifest, manifest.bot().seed(), ticks);
        String playProblem = !run.errors().isEmpty() ? "Laufzeitfehler: " + run.errors()
                : !run.finalChecksum().equals(replay.finalChecksum()) ? "nicht deterministisch: "
                + run.finalChecksum() + " != " + replay.finalChecksum()
                : run.dialogueSteps() == 0 ? "Bot hat keine Dialogzeile erreicht" : null;
        if (!record(outcomes, Stage.PLAYTHROUGH, playProblem == null,
                playProblem == null ? ticks + " Ticks, SHA-256 " + run.finalChecksum() : playProblem)) {
            return finish(dir, outcomes);
        }

        String vpakProblem = vpakRoundtrip(dir);
        if (!record(outcomes, Stage.VPAK_ROUNDTRIP, vpakProblem == null,
                vpakProblem == null ? "alle Einträge bytegleich" : vpakProblem)) {
            return finish(dir, outcomes);
        }

        String saveProblem = saveLoadInvariant(manifest, run);
        record(outcomes, Stage.SAVE_LOAD, saveProblem == null,
                saveProblem == null ? run.variables().size() + " Variablen und Skriptposition erhalten" : saveProblem);
        return finish(dir, outcomes);
    }

    /**
     * Erzeugt alle offiziellen Vorlagen samt Manifest in {@code workDir}.
     *
     * @param workDir Arbeitsverzeichnis
     * @return erzeugte Vorlagen-Wurzeln
     * @throws IOException bei Schreibfehlern
     */
    public static List<Path> materializeOfficialTemplates(Path workDir) throws IOException {
        List<Path> out = new ArrayList<>();
        for (ProjectTemplateGenerator.TemplateType type : ProjectTemplateGenerator.TemplateType.values()) {
            out.add(OfficialTemplateCatalog.materialize(type, workDir.resolve(type.name().toLowerCase(Locale.ROOT))));
        }
        return out;
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--official] [--work <dir>] [vorlagen-verzeichnis ...]}
     * @param out  Ausgabestrom
     * @return Exit-Code ({@code 0}, {@link #EXIT_USAGE} oder {@link #EXIT_TEMPLATE_DEFECT})
     */
    public static int runCli(String[] args, PrintStream out) {
        List<Path> templates = new ArrayList<>();
        boolean official = false;
        Path workDir = null;
        List<String> list = Arrays.asList(args);
        for (int i = 0; i < list.size(); i++) {
            String arg = list.get(i);
            if ("--official".equals(arg)) {
                official = true;
            } else if ("--work".equals(arg) && i + 1 < list.size()) {
                workDir = Path.of(list.get(++i));
            } else if (!arg.isBlank()) {
                templates.add(Path.of(arg));
            }
        }
        try {
            if (official) {
                Path base = workDir != null ? workDir : Files.createTempDirectory("kagayaki-templates");
                templates.addAll(0, materializeOfficialTemplates(base));
            }
        } catch (IOException ex) {
            out.println("validateAllTemplates: Vorlagen konnten nicht erzeugt werden: " + ex.getMessage());
            return EXIT_USAGE;
        }
        if (templates.isEmpty()) {
            out.println("Aufruf: TemplateValidationGate [--official] [--work <dir>] <vorlagen-verzeichnis>...");
            return EXIT_USAGE;
        }
        TemplateValidationGate gate = new TemplateValidationGate();
        int failed = 0;
        for (Path template : templates) {
            GateResult result = gate.validate(template);
            if (result.passed()) {
                out.println("PASSED " + template.getFileName() + " (" + Stage.values().length + "/"
                        + Stage.values().length + " Stufen)");
            } else {
                failed++;
                StageOutcome bad = result.outcomes().get(result.outcomes().size() - 1);
                out.println("FAILED " + template.getFileName() + " stage=" + bad.stage() + ": " + bad.message());
            }
        }
        out.println("validateAllTemplates: " + (templates.size() - failed) + "/" + templates.size() + " bestanden");
        return failed == 0 ? 0 : EXIT_TEMPLATE_DEFECT;
    }

    /**
     * CLI-Einstieg für den Gradle-Task {@code validateAllTemplates}.
     *
     * @param args siehe {@link #runCli(String[], PrintStream)}
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static boolean record(List<StageOutcome> outcomes, Stage stage, boolean passed, String message) {
        outcomes.add(new StageOutcome(stage, passed, message));
        return passed;
    }

    private static GateResult finish(Path dir, List<StageOutcome> outcomes) {
        Optional<Stage> failed = outcomes.stream().filter(o -> !o.passed()).map(StageOutcome::stage).findFirst();
        return new GateResult(dir, outcomes, failed);
    }

    private static String checkBudget(Path dir, TemplateManifest.AssetBudget budget) {
        Path assets = dir.resolve("assets");
        long total = 0;
        long texture = 0;
        long audio = 0;
        int files = 0;
        if (Files.isDirectory(assets)) {
            try (Stream<Path> walk = Files.walk(assets)) {
                for (Path file : walk.filter(Files::isRegularFile).toList()) {
                    long size = Files.size(file);
                    String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                    total += size;
                    files++;
                    if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
                        texture += size;
                    } else if (name.endsWith(".wav") || name.endsWith(".ogg") || name.endsWith(".opus")) {
                        audio += size;
                    }
                }
            } catch (IOException ex) {
                return "Assets nicht lesbar: " + ex.getMessage();
            }
        }
        if (total > budget.totalBytes()) {
            return "totalBytes " + total + " > " + budget.totalBytes();
        }
        if (texture > budget.textureBytes()) {
            return "textureBytes " + texture + " > " + budget.textureBytes();
        }
        if (audio > budget.audioBytes()) {
            return "audioBytes " + audio + " > " + budget.audioBytes();
        }
        if (files > budget.maxFiles()) {
            return "maxFiles " + files + " > " + budget.maxFiles();
        }
        return null;
    }

    private static String vpakRoundtrip(Path dir) {
        Path tmp = null;
        try {
            tmp = Files.createTempDirectory("kagayaki-gate-vpak");
            Path vpak = tmp.resolve("template.vpak");
            List<VpakArchiver.VpakEntryInfo> packed = VpakArchiver.pack(dir, vpak);
            if (packed.isEmpty()) {
                return "Archiv ist leer";
            }
            try (VpakArchiver.VpakArchive archive = VpakArchiver.open(vpak)) {
                for (String required : requiredEntries(dir)) {
                    if (!archive.contains(required)) {
                        return "Pflichteintrag fehlt im Archiv: " + required;
                    }
                }
                for (VpakArchiver.VpakEntryInfo entry : archive.listEntries()) {
                    byte[] original = Files.readAllBytes(dir.resolve(entry.path()));
                    if (!Arrays.equals(original, archive.readEntry(entry.path()))) {
                        return "Eintrag nach Roundtrip verändert: " + entry.path();
                    }
                }
            }
            return null;
        } catch (IOException | RuntimeException ex) {
            return ".vpak-Roundtrip fehlgeschlagen: " + ex.getMessage();
        } finally {
            deleteQuietly(tmp);
        }
    }

    private static List<String> requiredEntries(Path dir) throws IOException {
        List<String> out = new ArrayList<>();
        out.add("project.vjava.json");
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".vjava")).toList()) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                if (!rel.startsWith("saves/") && !rel.startsWith("build/") && !rel.startsWith("dist/")) {
                    out.add(rel);
                }
            }
        }
        return out;
    }

    private static String saveLoadInvariant(TemplateManifest manifest, TemplateBotRunner.BotRun run) {
        if (run.scriptPosition() == null) {
            return "keine Skriptposition zum Speichern";
        }
        Path tmp = null;
        try {
            tmp = Files.createTempDirectory("kagayaki-gate-save");
            SaveManager saves = new SaveManager(tmp);
            SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata("gate", manifest.id(),
                    Instant.EPOCH, run.scriptPosition().currentLabel(), "", run.ticks() / 60.0,
                    manifest.engineMinVersion(), 0, 0, new byte[0]);
            saves.saveSlot("gate", new SaveSlotData(meta, Map.copyOf(run.variables()), run.scriptPosition(),
                    List.of()));
            SaveSlotData loaded = saves.loadSlot("gate");
            for (Map.Entry<String, Object> e : run.variables().entrySet()) {
                Object back = loaded.variables().get(e.getKey());
                if (!sameValue(e.getValue(), back)) {
                    return "Variable '" + e.getKey() + "' verändert: " + e.getValue() + " -> " + back;
                }
            }
            SaveSlotData.SavedScriptPosition a = run.scriptPosition();
            SaveSlotData.SavedScriptPosition b = loaded.scriptPosition();
            if (b == null || !String.valueOf(a.currentLabel()).equals(String.valueOf(b.currentLabel()))
                    || a.statementIndex() != b.statementIndex()
                    || !String.valueOf(a.statusName()).equals(String.valueOf(b.statusName()))) {
                return "Skriptposition nach Laden verändert";
            }
            return null;
        } catch (IOException | RuntimeException ex) {
            return "Save/Load fehlgeschlagen: " + ex.getMessage();
        } finally {
            deleteQuietly(tmp);
        }
    }

    private static boolean sameValue(Object a, Object b) {
        if (a instanceof Number na && b instanceof Number nb) {
            return Double.compare(na.doubleValue(), nb.doubleValue()) == 0;
        }
        if (a instanceof Character c && b instanceof String s) {
            return s.equals(String.valueOf(c));
        }
        return a.equals(b);
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {
            // Temporäre Dateien – Aufräumfehler sind unkritisch.
        }
    }
}
