package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.core.PowerState;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.graphics.DualKawaseBlurPass;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.liveops.ModOverlay;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

/** Verdrahtung von Menüs, Mods und Audio-Bedienung (Kapitel 5, A11) in die Spiel-Laufzeit. */
final class MenusModsAudio {

    /** Screen mit den Untertitel-Vorgaben. */
    static final String CAPTION_SCREEN = "caption_styles";

    /** Screen mit dem Latenz-Test. */
    static final String LATENCY_SCREEN = "av_latency";

    private final ScreenManager screens;
    private final ScriptSession session;
    private final EngineAPI api;
    private final boolean glEnabled;
    private final CursorClickRippleEffect ripples = new CursorClickRippleEffect();
    private final AudioBusQuickMixerHud mixer;
    private final ControlsCheatSheetOverlay cheatSheet;
    private final InGameBugReportModal bugReport;
    private final MinigameOverlayContainer minigame;
    private final ColorBlindnessFilter previewFilter = new ColorBlindnessFilter();
    private DualKawaseBlurPass blur;
    private boolean bugRequested;
    private final QuickTypoReport typoReport;
    private boolean typoRequested;

    MenusModsAudio(ScriptSession session, EngineAPI api, ScreenManager screens, boolean glEnabled,
                   de.swfdtf.audio.AudioEngine audio, FontManager fonts, KeybindingRemapper keys,
                   ActionGlyphResolver glyphs, AdvDialogueScreen adv) {
        this.session = session;
        this.api = api;
        this.screens = screens;
        this.glEnabled = glEnabled;
        PreferencesState prefs = session.getPreferencesState();

        mixer = new AudioBusQuickMixerHud(audio, prefs);
        cheatSheet = new ControlsCheatSheetOverlay(keys, glyphs.actionStack(), glyphs, screens);
        bugReport = new InGameBugReportModal(screens, session.getSaveManager().getSavesDir().resolve("reports"));
        typoReport = new QuickTypoReport(screens, session.getSaveManager().getSavesDir().resolve("reports"));
        minigame = new MinigameOverlayContainer(screens, () -> {
            adv.setSkipActive(false);
            adv.setAutoSuspended(true);
        }, () -> adv.setAutoSuspended(false));
        register(mixer);
        register(cheatSheet);
        register(bugReport);
        register(typoReport);
        register(minigame);
        ripples.setVisible(false);
        screens.registerScreen(ripples);
        api.registerService(MinigameOverlayContainer.class, minigame);

        LocaleOpticalScaleTable scales = new LocaleOpticalScaleTable();
        api.registerService(LocaleOpticalScaleTable.class, scales);
        fonts.setLocaleTextScale(scales.factorFor(session.getLocalizationManager().getCurrentLanguage()));
        session.getLocalizationManager().addLanguageChangeListener(
                language -> fonts.setLocaleTextScale(scales.factorFor(language)));
    }

    private void register(Screen screen) {
        screen.setVisible(false);
        screens.registerScreen(screen);
    }

    /** Sprachbefehle; die Erkennung liefert Wörter an den angemeldeten Router. */
    void voiceCommands(Runnable advance, Runnable menu) {
        VoiceCommandUiRouter router = new VoiceCommandUiRouter(screens)
                .bind("speichern", QuickMenuScreen.SCREEN_NAME, "quickmenu-save")
                .bind("einstellungen", QuickMenuScreen.SCREEN_NAME, "quickmenu-prefs")
                .bind("weiter", () -> unlessModal(advance))
                .bind("menü", () -> unlessModal(menu));
        api.registerService(VoiceCommandUiRouter.class, router);
    }

    private boolean unlessModal(Runnable action) {
        if (screens.isModalActive()) {
            return false;
        }
        action.run();
        return true;
    }

    void captions(ClosedCaptionOverlayScreen overlay) {
        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(160.0f, 120.0f);
        VBox box = new VBox();
        box.setSpacing(16.0f);
        UiMediaSupport.styleModalCard(box);
        overlay.bindPreferences(session.getPreferencesState());
        box.addChild(new CaptionStylePresetsBar(session.getPreferencesState(), overlay::applyPreset));
        TextButton[] description = new TextButton[1];
        description[0] = UiMediaSupport.createActionButton(descriptionLabel(), 420.0f, 44.0f, () -> {
            PreferencesState prefs = session.getPreferencesState();
            prefs.setAudioDescription(!prefs.isAudioDescription());
            description[0].setText(descriptionLabel());
        });
        box.addChild(description[0]);
        TextButton[] sdh = new TextButton[1];
        sdh[0] = UiMediaSupport.createActionButton(sdhLabel(), 420.0f, 44.0f, () -> {
            PreferencesState prefs = session.getPreferencesState();
            prefs.setAccessibilitySdhCaptions(!prefs.isAccessibilitySdhCaptions());
            sdh[0].setText(sdhLabel());
        });
        box.addChild(sdh[0]);
        box.addChild(UiMediaSupport.createActionButton("Zurück", 200.0f, 44.0f,
                () -> screens.hideScreen(CAPTION_SCREEN)));
        backdrop.addChild(box);
        Screen screen = new Screen(CAPTION_SCREEN, SceneLayer.Z_MODAL + 1, true);
        screen.setRoot(backdrop);
        screen.addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(CAPTION_SCREEN));
        register(screen);
        CaptionStylePresetsBar.Preset stored =
                CaptionStylePresetsBar.Preset.byName(session.getPreferencesState().getCaptionPreset());
        if (stored != null) {
            overlay.applyPreset(stored);
        }
    }

    private String sdhLabel() {
        return "Geräuschbeschreibungen: "
                + (session.getPreferencesState().isAccessibilitySdhCaptions() ? "AN" : "AUS");
    }

    private String descriptionLabel() {
        return "Audiodeskription: " + (session.getPreferencesState().isAudioDescription() ? "AN" : "AUS");
    }

    void latency(AudioEngine audio) {
        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(160.0f, 120.0f);
        LatencyCalibrationPanel panel = new LatencyCalibrationPanel(session.getPreferencesState(),
                () -> audio.playUiCue("tone:880", 1.0f, 0.0f, 1.0f, 1.0f, 0.0));
        UiMediaSupport.styleModalCard(panel);
        panel.addChild(UiMediaSupport.createActionButton("Zurück", 200.0f, 44.0f,
                () -> screens.hideScreen(LATENCY_SCREEN)));
        backdrop.addChild(panel);
        Screen screen = new Screen(LATENCY_SCREEN, SceneLayer.Z_MODAL + 1, true);
        screen.setRoot(backdrop);
        screen.addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(LATENCY_SCREEN));
        register(screen);
    }

    void mods(Path projectRoot, MainMenuScreen mainMenu) {
        Path directory = projectRoot.resolve("mods");
        if (Files.isDirectory(directory)) {
            ModLibrary library = new ModLibrary(directory);
            VirtualFileSystem vfs = new VirtualFileSystem()
                    .mount(VirtualFileSystem.RES, new DirectoryVfsSource(projectRoot, false));
            ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
            TextureManager textures = api.getService(TextureManager.class);
            if (textures != null) {
                textures.setPathOverlay(overlay.pathOverlay(projectRoot));
            }
            overlay.addChangeListener(session.getSceneController()::refreshActiveAssets);
            Runnable applyOverlay = () -> {
                try {
                    overlay.apply(library.loadOrder());
                } catch (IOException ex) {
                    api.logWarn("Mod-Overlay konnte nicht angewendet werden: " + ex.getMessage());
                }
            };
            applyOverlay.run();
            session.setActiveModsSupplier(() -> {
                try {
                    return SaveModMismatchPanel.activeMods(library.loadOrder());
                } catch (IOException ex) {
                    return List.of();
                }
            });
            register(new ModLoadOrderScreen(library, screens).setOnApplied(applyOverlay));
            mainMenu.addMenuEntry("Mods", () -> screens.showScreen(ModLoadOrderScreen.SCREEN_NAME));
        }
    }

    void powerBadge(NotificationToastOverlay toasts) {
        PowerState.Probe probe = api.getService(PowerState.Probe.class);
        Executor executor = Runnable::run;
        if (probe == null) {
            if (!glEnabled) {
                return;
            }
            // Die Abfrage des Systems kann ein Fremdprogramm starten; nicht im Spiel-Takt.
            probe = PowerState.systemProbe();
            executor = ForkJoinPool.commonPool();
        }
        HandheldPowerBadgeWidget badge = new HandheldPowerBadgeWidget(probe, executor, toasts::pushToast);
        screens.showScreen(badge);
    }

    /** Ob ein Minispiel das Spiel anhält. */
    boolean paused() {
        return minigame.running();
    }

    void update(double dt, InputManager input) {
        boolean wanted = session.getPreferencesState().isClickRipples();
        ripples.setVisible(wanted);
        if (wanted && input != null) {
            ripples.observe(input, dt);
        }
    }

    /**
     * Tasten des Teils A11.
     *
     * @param keys    Belegung
     * @param pressed ob eine Taste gerade gedrückt wurde
     * @return ob eine Taste verbraucht wurde
     */
    boolean shortcuts(KeybindingRemapper keys, java.util.function.IntPredicate pressed) {
        if (cheatSheet.isVisible() && pressed.test(keys.getKeyCode("CheatSheet").orElse(GLFW.GLFW_KEY_F2))) {
            screens.hideScreen(ControlsCheatSheetOverlay.SCREEN_NAME);
            return true;
        }
        if (screens.isModalActive()) {
            return false;
        }
        if (pressed.test(keys.getKeyCode("CheatSheet").orElse(GLFW.GLFW_KEY_F2))) {
            screens.showScreen(cheatSheet);
            return true;
        }
        if (pressed.test(keys.getKeyCode("QuickMixer").orElse(GLFW.GLFW_KEY_F5))) {
            screens.toggleScreen(AudioBusQuickMixerHud.SCREEN_NAME);
            return true;
        }
        // Umschalt+F10 (#2772); F10 allein gehört der Telemetrie-Anzeige.
        if ((api.getInput().isKeyDown(GLFW.GLFW_KEY_LEFT_SHIFT)
                || api.getInput().isKeyDown(GLFW.GLFW_KEY_RIGHT_SHIFT)) && pressed.test(GLFW.GLFW_KEY_F10)) {
            typoRequested = true;
            return true;
        }
        if (pressed.test(keys.getKeyCode("BugReport").orElse(GLFW.GLFW_KEY_F12))) {
            bugRequested = true;
            return true;
        }
        return false;
    }

    /** Nach dem Zeichnen der Oberfläche: Bildschirmfoto für den Fehlerbericht, bevor sein Modal erscheint. */
    void afterUi(RenderPipeline2D pipeline) {
        if (typoRequested) {
            typoRequested = false;
            openTypoReport(pipeline.getOffscreenFramebuffer());
        }
        if (!bugRequested) {
            return;
        }
        bugRequested = false;
        Framebuffer frame = pipeline.getOffscreenFramebuffer();
        ScriptRuntime runtime = session.getRuntime();
        ScriptRuntime.DialoguePrompt line = runtime.getActiveDialogue();
        bugReport.open(frame.getWidth(), frame.getHeight(), frame.readPixelsRgba(),
                line == null ? "" : line.speakerName() + ": " + line.interpolatedText(),
                session.getStateStore().snapshotMap());
    }

    private void openTypoReport(Framebuffer frame) {
        ScriptRuntime.DialoguePrompt line = session.getRuntime().getActiveDialogue();
        if (line == null) {
            return;
        }
        byte[] png;
        try {
            png = QuickTypoReport.png(frame.getWidth(), frame.getHeight(), frame.readPixelsRgba());
        } catch (java.io.IOException ex) {
            png = new byte[0];
        }
        typoReport.open(line.lineId(), session.getLocalizationManager().getCurrentLanguage(),
                line.interpolatedText(), png);
    }

    /** Studio-Vorschaufilter ({@code #1981}): wirkt nur auf das Bild, nie auf Einstellungen. */
    void studioPreview(RenderPipeline2D pipeline, ColorBlindnessFilter playerFilter) {
        Object name = api.getProperty("studio.previewFilter");
        AccessibilitySimulatorToolbar.Mode mode = name == null ? AccessibilitySimulatorToolbar.Mode.NONE
                : AccessibilitySimulatorToolbar.Mode.valueOf(name.toString());
        previewFilter.setMode(mode.colors());
        pipeline.setColorBlindnessFilter(mode.colors() == ColorBlindnessFilter.AccessibilityMode.NONE
                ? playerFilter : previewFilter);
        if (mode == AccessibilitySimulatorToolbar.Mode.BLUR) {
            Framebuffer frame = pipeline.getOffscreenFramebuffer();
            if (blur == null) {
                blur = new DualKawaseBlurPass(frame.getWidth(), frame.getHeight());
            }
            blur.render(frame.getTextureId(), frame.getFboId());
        }
    }

    void dispose() {
        if (blur != null) {
            blur.close();
            blur = null;
        }
    }
}
