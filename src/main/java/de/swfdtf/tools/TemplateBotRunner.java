package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.gameplay.GenreSubsystem;
import de.swfdtf.gameplay.GenreSubsystemRegistry;
import de.swfdtf.gameplay.SeededRandom;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveSlotData;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Deterministische Headless-Playthrough-Engine für Vorlagen ({@code #3023}). Ein skriptgesteuerter Bot wählt mit
 * festem {@link SeededRandom}-Seed in jedem 60-Hz-Tick eine Aktion – Bewegung (über die Input-Map des
 * Manifests), Kampf, Kartenwahl, Dialog/Menüwahl im {@link ScriptRuntime} oder einen Genre-Modul-Befehl – und
 * führt anschließend alle aktiven Genre-Module ({@link GenreSubsystemRegistry}) sowie die Skriptzeit um einen
 * festen Schritt weiter. Nach jedem Tick fließt ein kanonischer Zustandsdatensatz in eine fortlaufende
 * SHA-256-Prüfsumme; gleicher Seed ergibt bitidentische Prüfsummen.
 *
 * <p>Nicht-primitive Skriptvariablen (Java-Objekte aus {@code @->{ }<<}-Blöcken) gehen nur mit ihrem Klassennamen
 * in die Prüfsumme ein, da ihre {@code toString()}-Darstellung Identitäts-Hashes enthalten kann.</p>
 */
public final class TemplateBotRunner {

    /** Fester Simulationsschritt in Sekunden (60 Hz). */
    public static final double TICK_SECONDS = 1.0 / 60.0;
    /** Abstand der Zwischen-Prüfsummen in Ticks. */
    public static final int CHECKPOINT_INTERVAL = 500;

    private static final int WORLD_WIDTH = 1920;
    private static final int WORLD_HEIGHT = 1080;
    private static final int MOVE_STEP = 8;

    /** Aktionskategorie des Bots. */
    public enum BotAction {
        /** Bewegungseingabe über {@code move_*}-Aktionen der Input-Map. */
        MOVE,
        /** Kampfaktion (Grid-/Party-Modul oder eingebautes Duell). */
        COMBAT,
        /** Kartenwahl im Deckbuilding-Modul. */
        CARDS,
        /** Dialog fortsetzen bzw. Menüoption wählen. */
        DIALOGUE,
        /** Sonstiger Befehl eines aktiven Genre-Moduls. */
        GENRE
    }

    /**
     * Ergebnis eines Bot-Laufs.
     *
     * @param templateId     Vorlagen-ID
     * @param seed           verwendeter Seed
     * @param ticks          simulierte Ticks
     * @param finalChecksum  SHA-256 über alle Tick-Zustände (hexadezimal)
     * @param checkpoints    Zwischen-Prüfsummen alle {@link #CHECKPOINT_INTERVAL} Ticks
     * @param actionCounts   Anzahl ausgeführter Aktionen je Kategorie
     * @param dialogueSteps  fortgesetzte Dialogzeilen
     * @param choicesTaken   gewählte Menüoptionen
     * @param scriptRestarts Neustarts nach Skriptende
     * @param errors         aufgetretene Laufzeitfehler (leer = sauber)
     * @param finalState     kanonischer Endzustand
     * @param variables      primitive Skriptvariablen am Ende (Zahlen, Strings, Booleans; ohne {@code null})
     * @param scriptPosition gespeicherte Skriptposition am Ende ({@code null}, falls kein Skript lief)
     */
    public record BotRun(
            String templateId,
            long seed,
            int ticks,
            String finalChecksum,
            List<String> checkpoints,
            SortedMap<String, Integer> actionCounts,
            int dialogueSteps,
            int choicesTaken,
            int scriptRestarts,
            List<String> errors,
            SortedMap<String, String> finalState,
            SortedMap<String, Object> variables,
            SaveSlotData.SavedScriptPosition scriptPosition
    ) {
        /** Kopiert alle Sammlungen unveränderlich. */
        public BotRun {
            checkpoints = List.copyOf(checkpoints);
            actionCounts = Collections.unmodifiableSortedMap(new TreeMap<>(actionCounts));
            errors = List.copyOf(errors);
            finalState = Collections.unmodifiableSortedMap(new TreeMap<>(finalState));
            variables = Collections.unmodifiableSortedMap(new TreeMap<>(variables));
        }
    }

    /** Erzeugt einen Runner. */
    public TemplateBotRunner() {
    }

    /**
     * Führt einen Lauf mit dem Bot-Profil des Manifests aus.
     *
     * @param templateDir Vorlagen-Wurzel
     * @param manifest    validiertes Manifest
     * @return Ergebnis
     */
    public BotRun run(Path templateDir, TemplateManifest manifest) {
        return run(templateDir, manifest, manifest.bot().seed(), manifest.bot().ticks());
    }

    /**
     * Führt einen deterministischen Bot-Lauf aus.
     *
     * @param templateDir Vorlagen-Wurzel (mit {@code project.vjava.json})
     * @param manifest    validiertes Manifest
     * @param seed        PRNG-Seed
     * @param ticks       Anzahl Ticks ({@code > 0})
     * @return Ergebnis mit Prüfsummen
     */
    public BotRun run(Path templateDir, TemplateManifest manifest, long seed, int ticks) {
        Objects.requireNonNull(templateDir, "templateDir");
        Objects.requireNonNull(manifest, "manifest");
        if (ticks <= 0) {
            throw new IllegalArgumentException("ticks muss > 0 sein");
        }
        return new Session(templateDir, manifest, seed).run(ticks);
    }

    /** Ein einzelner, in sich geschlossener Lauf. */
    private static final class Session {
        private final TemplateManifest manifest;
        private final long seed;
        private final SeededRandom rng;
        private final GenreSubsystemRegistry registry = GenreSubsystemRegistry.withDefaults();
        private final List<BotAction> actions = new ArrayList<>();
        private final SortedMap<String, Integer> actionCounts = new TreeMap<>();
        private final List<String> errors = new ArrayList<>();
        private final MessageDigest digest;
        private ScriptRuntime runtime;
        private int x = WORLD_WIDTH / 2;
        private int y = WORLD_HEIGHT / 2;
        private int heroHp = 30;
        private int foeHp = 20;
        private int duelsWon;
        private int dialogueSteps;
        private int choicesTaken;
        private int restarts;

        private Session(Path templateDir, TemplateManifest manifest, long seed) {
            this.manifest = manifest;
            this.seed = seed;
            this.rng = SeededRandom.derive(seed, "bot:" + manifest.id());
            try {
                this.digest = MessageDigest.getInstance("SHA-256");
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
            }
            for (String module : manifest.modules()) {
                registry.idForModule(module).ifPresent(id -> registry.activate(id, seed));
            }
            if (!manifest.actionsWithPrefix("move_").isEmpty()) {
                actions.add(BotAction.MOVE);
            }
            actions.add(BotAction.COMBAT);
            if (registry.active("deckbuilding").isPresent()) {
                actions.add(BotAction.CARDS);
            }
            startScript(templateDir);
            if (runtime != null) {
                actions.add(BotAction.DIALOGUE);
            }
            if (!registry.activeSubsystems().isEmpty()) {
                actions.add(BotAction.GENRE);
            }
        }

        private void startScript(Path templateDir) {
            try {
                VJavaAst.ProjectAst project = ProjectScanner.scan(templateDir);
                EngineAPI engine = new EngineAPI(EngineConfig.builder()
                        .projectDir(project.projectRoot()).headless(true).build());
                engine.getLogger().setConsoleOutputEnabled(false);
                runtime = new ScriptRuntime(project, engine);
                runtime.start();
            } catch (RuntimeException ex) {
                errors.add("tick 0: Skriptstart fehlgeschlagen: " + describe(ex));
                runtime = null;
            }
        }

        private BotRun run(int ticks) {
            List<String> checkpoints = new ArrayList<>();
            SortedMap<String, String> state = new TreeMap<>();
            for (int tick = 1; tick <= ticks; tick++) {
                BotAction action = actions.get(rng.nextInt(actions.size()));
                actionCounts.merge(action.name(), 1, Integer::sum);
                try {
                    perform(action);
                    registry.tickAll();
                } catch (RuntimeException ex) {
                    errors.add("tick " + tick + " (" + action + "): " + describe(ex));
                    if (action == BotAction.DIALOGUE) {
                        disableScript();
                    }
                }
                if (runtime != null) {
                    try {
                        runtime.update(TICK_SECONDS);
                    } catch (RuntimeException ex) {
                        errors.add("tick " + tick + " (update): " + describe(ex));
                        disableScript();
                    }
                }
                state = captureState(tick);
                for (Map.Entry<String, String> e : state.entrySet()) {
                    digest.update((e.getKey() + "=" + e.getValue() + "\n").getBytes(StandardCharsets.UTF_8));
                }
                if (tick % CHECKPOINT_INTERVAL == 0) {
                    checkpoints.add(currentHex());
                }
            }
            String finalChecksum = currentHex();
            SaveSlotData.SavedScriptPosition position = runtime != null ? runtime.toSavedPosition() : null;
            BotRun result = new BotRun(manifest.id(), seed, ticks, finalChecksum, checkpoints, actionCounts,
                    dialogueSteps, choicesTaken, restarts, errors, state, primitiveVariables(), position);
            registry.disposeAll();
            return result;
        }

        private void perform(BotAction action) {
            switch (action) {
                case MOVE -> move();
                case COMBAT -> combat();
                case CARDS -> genreCommand(registry.active("deckbuilding").orElseThrow());
                case DIALOGUE -> dialogue();
                case GENRE -> {
                    List<GenreSubsystem> active = List.copyOf(registry.activeSubsystems());
                    genreCommand(active.get(rng.nextInt(active.size())));
                }
            }
        }

        private void move() {
            List<String> moves = manifest.actionsWithPrefix("move_");
            String move = moves.get(rng.nextInt(moves.size()));
            List<String> keys = manifest.inputMaps().get(move);
            String key = keys.get(rng.nextInt(keys.size()));
            int dx = move.endsWith("left") ? -1 : move.endsWith("right") ? 1 : 0;
            int dy = move.endsWith("up") ? -1 : move.endsWith("down") ? 1 : 0;
            x = Math.max(0, Math.min(WORLD_WIDTH, x + dx * MOVE_STEP));
            y = Math.max(0, Math.min(WORLD_HEIGHT, y + dy * MOVE_STEP));
            actionCounts.merge("key:" + key, 1, Integer::sum);
            registry.active("platformer").ifPresent(p -> {
                if (dy < 0) {
                    p.execute("jump", List.of());
                } else {
                    p.execute("move", List.of(Integer.toString(dx)));
                }
            });
        }

        private void combat() {
            if (registry.active("grid_tactics").isPresent()) {
                genreCommand(registry.active("grid_tactics").get());
            } else if (registry.active("rpg_party").isPresent()) {
                genreCommand(registry.active("rpg_party").get());
            } else {
                foeHp -= 1 + rng.nextInt(6);
                heroHp -= rng.nextInt(3);
                if (foeHp <= 0) {
                    duelsWon++;
                    foeHp = 20 + 2 * duelsWon;
                }
                if (heroHp <= 0) {
                    heroHp = 30;
                }
            }
        }

        private void genreCommand(GenreSubsystem subsystem) {
            List<List<String>> suggestions = subsystem.suggestedCommands();
            if (suggestions.isEmpty()) {
                return;
            }
            List<String> line = suggestions.get(rng.nextInt(suggestions.size()));
            String result = subsystem.execute(line.get(0), line.subList(1, line.size()));
            actionCounts.merge("genre:" + subsystem.id() + ":" + (result.startsWith("rejected") ? "rejected" : "ok"),
                    1, Integer::sum);
        }

        private void dialogue() {
            switch (runtime.getStatus()) {
                case WAITING_MENU -> {
                    ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
                    List<ScriptRuntime.ChoiceOption> options = menu == null ? List.of()
                            : menu.options().stream().filter(o -> o.visible() && o.enabled()).toList();
                    if (options.isEmpty()) {
                        throw new IllegalStateException("Menü ohne wählbare Option in Label "
                                + runtime.getCurrentLabel());
                    }
                    runtime.choose(options.get(rng.nextInt(options.size())).index());
                    choicesTaken++;
                }
                case WAITING_INPUT -> {
                    ScriptRuntime.InputPrompt input = runtime.getActiveInput();
                    String value = input != null && input.defaultValue() != null && !input.defaultValue().isBlank()
                            ? input.defaultValue() : "Bot" + rng.nextInt(100);
                    runtime.submitInput(value);
                }
                case PAUSING -> runtime.update(Math.max(TICK_SECONDS, runtime.getPauseRemainingSeconds() + 0.001));
                case ENDED -> {
                    restarts++;
                    runtime.start();
                }
                default -> {
                    dialogueSteps++;
                    runtime.advance();
                }
            }
        }

        private void disableScript() {
            runtime = null;
            actions.remove(BotAction.DIALOGUE);
        }

        private SortedMap<String, String> captureState(int tick) {
            SortedMap<String, String> state = new TreeMap<>(registry.snapshot());
            state.put("bot.tick", Integer.toString(tick));
            state.put("bot.avatar", x + "," + y);
            state.put("bot.duel", heroHp + "/" + foeHp + "/" + duelsWon);
            state.put("bot.counts", dialogueSteps + "/" + choicesTaken + "/" + restarts);
            if (runtime != null) {
                state.put("script.position", runtime.getCurrentLabel() + "#" + runtime.getStatementIndex()
                        + ":" + runtime.getStatus());
                for (Map.Entry<String, Object> e : runtime.getStateStore().snapshotMap().entrySet()) {
                    Object v = e.getValue();
                    String text = isPrimitive(v) ? String.valueOf(v) : "<" + v.getClass().getName() + ">";
                    state.put("var." + e.getKey(), text);
                }
            }
            return state;
        }

        private SortedMap<String, Object> primitiveVariables() {
            SortedMap<String, Object> out = new TreeMap<>();
            if (runtime == null) {
                return out;
            }
            for (Map.Entry<String, Object> e : runtime.getStateStore().snapshotMap().entrySet()) {
                if (e.getValue() != null && isPrimitive(e.getValue())) {
                    out.put(e.getKey(), e.getValue());
                }
            }
            return out;
        }

        private static boolean isPrimitive(Object v) {
            return v == null || v instanceof Number || v instanceof String || v instanceof Boolean
                    || v instanceof Character;
        }

        private String currentHex() {
            try {
                return HexFormat.of().formatHex(((MessageDigest) digest.clone()).digest());
            } catch (CloneNotSupportedException ex) {
                throw new IllegalStateException(ex);
            }
        }

        private static String describe(RuntimeException ex) {
            return ex.getClass().getSimpleName() + (ex.getMessage() != null ? ": " + ex.getMessage() : "");
        }
    }
}
