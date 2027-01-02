package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.ChapterRegistry;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.QuestJournal;
import de.swfdtf.state.QuoteBook;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** Verdrahtung der Komfort-Overlays (Kapitel 5, A12) in die Spiel-Laufzeit. */
final class ComfortOverlays {

    private static final String SEEN = "__label_seen:";

    /** Was die Laufzeit beisteuert. */
    record Host(ScriptSession session, EngineAPI api, ScreenManager screens, TextureManager textures,
            FontManager fonts, CodexGlossaryManager codex, ChapterRegistry chapters, QuoteBook quotes,
            NotificationToastOverlay toasts, boolean glEnabled, Runnable hideMainMenus) {
    }

    private final Host host;
    private final Path projectRoot;
    private final StatusVignetteOverlay vignette;
    private final FocusLossPauseOverlay focusPause;
    private final InputTimingAccessibilityPanel timing;
    private final ChoiceStatsScreen choiceStats;
    private final InlineStickerPickerPopup stickers;
    private final GamepadChordHintBar chords;
    private final UiAtlasProfilerOverlay profiler;
    private final TextPerfOverlay textPerf;
    private final FontPairingTester pairing;
    private final DialogueBranchGraphOverlay branches;
    private LoadingLoreScreen loading;
    private boolean statsDue;
    private boolean ended;

    ComfortOverlays(Host host, List<GamepadChordHintBar.Chord> chordList) {
        this.host = host;
        ScriptSession session = host.session();
        ScreenManager screens = host.screens();
        PreferencesState prefs = session.getPreferencesState();
        this.projectRoot = host.api().getConfig().projectDir().toAbsolutePath().normalize();

        vignette = new StatusVignetteOverlay(prefs, this::statusVariables);
        focusPause = new FocusLossPauseOverlay(prefs);
        timing = new InputTimingAccessibilityPanel(prefs, screens);
        InputTimingAccessibilityPanel.apply(prefs);
        choiceStats = new ChoiceStatsScreen(session.getPersistentState(),
                () -> session.getStateStore().snapshotMap(), screens);
        stickers = new InlineStickerPickerPopup(screens, session.getPersistentState());
        chords = new GamepadChordHintBar(chordList);
        profiler = new UiAtlasProfilerOverlay(host.fonts(), host.textures());
        textPerf = new TextPerfOverlay();
        pairing = new FontPairingTester(host.api().getConfig().projectDir());
        branches = new DialogueBranchGraphOverlay(this::branchGraph,
                label -> session.getPersistentState().get(SEEN + label) != null,
                () -> session.getRuntime().getCurrentLabel(), this::jumpTo, screens);
        for (Screen screen : List.of(vignette, focusPause, timing, choiceStats, stickers, chords, profiler,
                branches, textPerf, pairing)) {
            screen.setVisible(false);
            screens.registerScreen(screen);
        }
        session.getRuntime().setLabelListener(this::entered);
        host.api().registerService(UiAtlasProfilerOverlay.class, profiler);
        host.api().registerService(DialogueBranchGraphOverlay.class, branches);
        loadingScreen();
    }

    private void loadingScreen() {
        Object config = host.session().getRuntime().getProjectAst().configValues().get("loading_tips");
        if (config == null) {
            return;
        }
        List<LoadingLoreCarouselWidget.Tip> tips = new ArrayList<>();
        for (String entry : config.toString().replace("\"", "").split("\\|")) {
            int eq = entry.indexOf('=');
            boolean image = eq > 0 && entry.substring(0, eq).strip().toLowerCase(Locale.ROOT)
                    .matches(".*\\.(png|jpe?g)");
            String text = (image ? entry.substring(eq + 1) : entry).strip();
            if (!text.isEmpty()) {
                tips.add(new LoadingLoreCarouselWidget.Tip(image ? entry.substring(0, eq).strip() : "", text));
            }
        }
        if (!tips.isEmpty()) {
            loading = new LoadingLoreScreen(tips, host.screens());
            host.screens().registerScreen(loading);
        }
    }

    /** Neues Spiel: mit {@code config: loading_tips} erst die Bilder auf dem Lade-Thread dekodieren. */
    void startGame() {
        if (loading == null) {
            host.session().start();
            return;
        }
        List<Runnable> jobs = new ArrayList<>();
        Path assets = projectRoot.resolve("assets");
        if (Files.isDirectory(assets)) {
            try (Stream<Path> files = Files.walk(assets)) {
                files.filter(p -> p.toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)")).sorted()
                        .forEach(p -> jobs.add(() -> host.textures().preloadAsync(p).join()));
            } catch (IOException ex) {
                host.api().logWarn("Vorladen übersprungen: " + ex.getMessage());
            }
        }
        loading.load(jobs, () -> {
            if (host.glEnabled()) {
                host.textures().uploadPreloadedTextures();
            }
            host.session().start();
        });
    }

    // Besuchte Labels merken; der Beginn eines späteren Kapitels schließt das vorige ab (#1991).
    private void entered(String label) {
        host.session().getPersistentState().set(SEEN + label, Boolean.TRUE);
        if (host.chapters().listAll().stream().skip(1).anyMatch(c -> c.startLabel().equals(label))) {
            statsDue = true;
        }
    }

    // Den Graphen liefert das Studio; ohne Studio bleibt das Overlay leer.
    private DialogueBranchGraphOverlay.Graph branchGraph() {
        DialogueBranchGraphOverlay.GraphSource source =
                host.api().getService(DialogueBranchGraphOverlay.GraphSource.class);
        return source != null ? source.graph() : new DialogueBranchGraphOverlay.Graph(List.of(), List.of());
    }

    private void jumpTo(DialogueBranchGraphOverlay.Node node) {
        host.screens().hideScreenImmediate(DialogueBranchGraphOverlay.SCREEN_NAME);
        host.hideMainMenus().run();
        host.session().getRuntime().jumpToLabel(node.label());
        DialogueBranchGraphOverlay.SourceOpener opener =
                host.api().getService(DialogueBranchGraphOverlay.SourceOpener.class);
        if (opener != null && node.file() != null) {
            opener.open(node.file(), node.line());
        } else {
            host.toasts().pushToast("Sprung", node.label() + " — " + node.file() + ":" + node.line());
        }
    }

    private Map<String, Object> statusVariables() {
        Map<String, Object> values = new java.util.HashMap<>();
        for (String name : List.of("status_health", "status_frost", "status_poison")) {
            Object value = host.session().getStateStore().get(name);
            if (value != null) {
                values.put(name, value);
            }
        }
        return values;
    }

    void preferences(PreferencesScreen screen) {
        PreferencesState prefs = host.session().getPreferencesState();
        screen.addExtraRow("Eingabe-Timing", () -> "Öffnen",
                () -> host.screens().showScreen(InputTimingAccessibilityPanel.SCREEN_NAME));
        screen.addExtraRow("Ruhige Status-Anzeige", () -> onOff(prefs.isStaticStatusVignette()),
                () -> prefs.setStaticStatusVignette(!prefs.isStaticStatusVignette()));
        screen.addExtraRow("Pause ohne Fokus", () -> onOff(prefs.isPauseOnFocusLoss()),
                () -> prefs.setPauseOnFocusLoss(!prefs.isPauseOnFocusLoss()));
        screen.addExtraRow("Weiter nur per Klick", () -> onOff(prefs.isResumeOnClick()),
                () -> prefs.setResumeOnClick(!prefs.isResumeOnClick()));
        screen.addExtraRow("Text vertonter Zeilen", () -> onOff(prefs.isVoiceSubtitles()),
                () -> prefs.setVoiceSubtitles(!prefs.isVoiceSubtitles()));
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    /** Codex, Notizen, Quests und Protokoll als Markdown neben die Spielstände schreiben ({@code #2001}). */
    void exportCodex() {
        ScriptSession session = host.session();
        List<CodexGlossaryManager.CodexEntry> unlocked = host.codex().listAll().stream()
                .filter(e -> host.codex().isUnlocked(e.id())).toList();
        CodexMarkdownExporter.Content content = new CodexMarkdownExporter.Content(unlocked, session.getJournal(),
                host.quotes().listQuotes(), host.api().getService(QuestJournal.class),
                session.getHistoryLog().getEntries());
        try {
            Path file = CodexMarkdownExporter.write(content,
                    session.getSaveManager().getSavesDir().resolve("export").resolve("codex.md"));
            host.toasts().pushToast("Export", "Gespeichert: " + file.getFileName());
        } catch (IOException ex) {
            host.api().logError("Codex-Export fehlgeschlagen: " + ex.getMessage());
        }
    }

    /**
     * Screen-Aktion {@code StickerPicker("variable")}: hängt den gewählten Sticker an die Variable an.
     *
     * @param variable Skriptvariable
     */
    void pickSticker(String variable) {
        stickers.open(sticker -> {
            Object old = host.session().getStateStore().get(variable);
            host.session().getStateStore().set(variable, (old == null ? "" : old.toString()) + sticker);
        });
    }

    /** Entscheidung für die Statistik zählen. */
    void recordChoice(List<String> options, String picked) {
        ScriptSession session = host.session();
        ChoiceStatsScreen.record(session.getPersistentState(), session.getStateStore()::set,
                session.getRuntime().getCurrentLabel(), options, picked);
    }

    /**
     * Fokus-Pause, einmal je Frame.
     *
     * @param input Eingaben oder {@code null}
     * @return ob Spiel, Timer und Minispiele stehen
     */
    boolean focusPaused(InputManager input) {
        return input != null && focusPause.observe(input.isWindowFocused());
    }

    /**
     * Gamepad-Chords.
     *
     * @param input Eingaben
     * @param act   ob Chords auslösen dürfen
     * @return ob ein Modifikator gehalten wird
     */
    boolean chords(InputManager input, boolean act) {
        return chords.observe(input, act);
    }

    boolean leftBumperTapped() {
        return chords.tapped();
    }

    /** Entwickler-Kürzel: {@code Shift+F11} Atlas, im Studio {@code Shift+G/P/K} Zweige, Text, Schriften. */
    boolean developerShortcuts(boolean shift, java.util.function.IntPredicate pressed) {
        if (shift && pressed.test(GLFW.GLFW_KEY_F11)) {
            host.screens().toggleScreen(UiAtlasProfilerOverlay.SCREEN_NAME);
            return true;
        }
        if (shift && host.api().getConfig().isStudioMode() && pressed.test(GLFW.GLFW_KEY_P)) {
            host.screens().toggleScreen(TextPerfOverlay.SCREEN_NAME);
            return true;
        }
        if (shift && host.api().getConfig().isStudioMode() && pressed.test(GLFW.GLFW_KEY_K)) {
            host.screens().toggleScreen(FontPairingTester.SCREEN_NAME);
            return true;
        }
        if (shift && host.api().getConfig().isStudioMode() && pressed.test(GLFW.GLFW_KEY_G)) {
            host.screens().toggleScreen(DialogueBranchGraphOverlay.SCREEN_NAME);
            return true;
        }
        return false;
    }

    /**
     * Zustandsabhängige Overlays.
     *
     * @param playing ob eine Partie läuft bzw. gerade endete
     */
    void update(boolean playing) {
        vignette.update(0.0);
        vignette.setVisible(playing && vignette.status() != null);
        boolean atEnd = host.session().getRuntime().getStatus() == ScriptRuntime.Status.ENDED;
        statsDue |= atEnd && !ended;
        ended = atEnd;
        if (statsDue && !host.screens().isModalActive()) {
            statsDue = false;
            if (!choiceStats.donuts().isEmpty()) {
                host.screens().showScreen(choiceStats);
            }
        }
    }
}
