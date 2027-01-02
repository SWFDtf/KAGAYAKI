package de.swfdtf.ui;

import de.swfdtf.audio.AmbientCrossfadeMixer;
import de.swfdtf.audio.AudioCueRegistry;
import de.swfdtf.audio.AudioDuckingController;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.AudioReactiveEnvelope;
import de.swfdtf.audio.ClosedCaptionQueue;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.audio.TextToSpeechService;
import de.swfdtf.audio.VoicePlaybackBookmark;
import de.swfdtf.core.DeviceTextScale;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.GameClock;
import de.swfdtf.core.GameHost;
import de.swfdtf.core.GamepadNavigationRouter;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.core.LowMemoryProfile;
import de.swfdtf.core.PortraitLayout;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.graphics.AnimationEngine;
import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.IRenderPipeline;
import de.swfdtf.graphics.MovieSprite;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.PhotoModeController;
import de.swfdtf.graphics.RenderMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.Transition;
import de.swfdtf.graphics.TransitionManager;
import de.swfdtf.graphics.UiOverdrawHeatmapPass;
import de.swfdtf.graphics.VideoPlayer;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.CompiledGameJar;
import de.swfdtf.parser.PrecompiledGame;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.AutoSaveScheduler;
import de.swfdtf.state.ChapterRegistry;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.GalleryManager;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.QuoteBook;
import de.swfdtf.state.RelationshipAffinityTracker;
import de.swfdtf.state.SaveSlotData;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Full gameplay runtime coordinator hosted by {@link EngineApplication}.
 *
 * <p>Wires {@link ProjectScanner}, {@link ScriptSession}, {@link AudioEngine},
 * {@link LipSyncAnalyzer}, {@link TextToSpeechService}, {@link AnimationEngine},
 * {@link TransitionManager}, {@link FontManager}, {@link TextureManager}, {@link ScreenManager},
 * all three dialogue screens (ADV/NVL/Bubble), all built-in Dark-Slate screens,
 * accessibility shortcuts, and (in Studio mode only) dynamic developer overlays.</p>
 */
public final class GameRuntimeCoordinator implements GameHost {

    private static final String LIVE_DIRECTOR_CLASS = "de.swfdtf.tools.LiveDirectorOverlay";
    private static final String DEVELOPER_INSPECTORS_CLASS = "de.swfdtf.tools.DeveloperInspectors";
    private static final String COLLISION_DEBUG_TAG = "collision_debug_overlay";
    private static final float ACTION_PROMPT_MAX_DISTANCE = 160.0f;
    /** Screen dieses Namens wird als dauerhaftes HUD eines Projekts direkt eingeblendet (#3028). */
    private static final String PERSISTENT_HUD_SCREEN = "persistent_hud";

    private EngineApplication app;
    private EngineAPI api;
    private boolean glEnabled;

    private TextureManager textureManager;
    private FontManager fontManager;
    private final UiAudioThemeSheet uiAudioTheme = new UiAudioThemeSheet();
    private AudioEngine audioEngine;
    private final AudioReactiveEnvelope audioReactive = new AudioReactiveEnvelope();
    private LipSyncAnalyzer lipSyncAnalyzer;
    private TextToSpeechService ttsService;
    private AnimationEngine animationEngine;
    private TransitionManager transitionManager;
    private ScreenManager screenManager;
    private ActionGlyphResolver glyphResolver;
    private GamepadHintScreen gamepadHintScreen;
    private ScriptSession session;
    private AutoSaveScheduler autoSaveScheduler;
    private ScriptRuntime.Status lastObservedRuntimeStatus = ScriptRuntime.Status.READY;

    private de.swfdtf.graphics.stage3d.render.Stage3DBackdrop stageBackdrop;
    private Stage3DScriptWatch scriptWatch3d;
    private Runnable fontWatch;
    private GameDrawing gameDraw;
    private final Stage3DControls stageControls = new Stage3DControls();

    private AdvDialogueScreen advScreen;
    /** Vom Plattform-Overlay angehaltene Videos (nur diese laufen beim Schließen weiter). */
    private final List<VideoPlayer> overlayPausedVideos = new ArrayList<>();
    private SceneGraph overlaySceneGraph;
    private NvlDialogueScreen nvlScreen;
    private BubbleDialogueScreen bubbleScreen;
    private QuickMenuScreen quickMenuScreen;
    private ActionPillScreen actionPill;
    private ChoiceMenuScreen choiceMenuScreen;
    private InputOverlayScreen inputOverlayScreen;
    private MainMenuScreen mainMenuScreen;
    private SaveLoadScreen saveLoadScreen;
    private PreferencesScreen preferencesScreen;
    private ControlsScreen controlsScreen;
    private AboutScreen aboutScreen;
    private CreditsScreen creditsScreen;
    private HistoryLogScreen historyLogScreen;
    private GalleryScreen galleryScreen;
    private MusicRoomScreen musicRoomScreen;
    private EndingsTreeScreen endingsTreeScreen;
    private AchievementsScreen achievementsScreen;
    private NotificationToastOverlay toastOverlay;
    private ClosedCaptionOverlayScreen closedCaptionOverlay;
    private ActionPromptOverlayScreen actionPromptOverlay;
    private ConfirmationDialogScreen confirmationDialogScreen;
    private CodexScreen codexScreen;
    private ChapterSelectScreen chapterSelectScreen;
    private RelationshipOverviewScreen relationshipOverviewScreen;
    private QuoteBookScreen quoteBookScreen;
    private KeybindingRemapper keybindingRemapper;
    private ColorBlindnessFilter colorBlindnessFilter;
    private final ColorVisionSupport colorVision = new ColorVisionSupport();

    private CodexGlossaryManager codexGlossaryManager;
    private ChapterRegistry chapterRegistry;
    private RelationshipAffinityTracker relationshipTracker;
    private QuoteBook quoteBook;

    private Screen liveDirectorScreen;
    private Screen developerInspectorsScreen;
    private final UiThemeTokenSheet themeSheet = new UiThemeTokenSheet();

    private IdleAttractDemoOverlay attractOverlay;
    private PhotoModeHudScreen photoHud;
    private QuakeStyleDevConsole devConsole;
    private TelemetryCornerHud telemetryHud;
    private PlayerJournalScratchpad journal;
    private StudioThemePipetteTool pipette;
    private HapticUiBoundaryFeedback haptics;
    private MenusModsAudio extras;
    private ComfortOverlays comfort;
    private CrashRecoveryPromptScreen recovery;
    private Path crashSaves;
    private boolean crashed;

    private final boolean[] prevKeys = new boolean[512];
    private String lastSpokenLineId = "";
    private boolean autoStartMainMenu = true;
    private boolean collisionDebugOverlayEnabled = false;
    private boolean uiOverdrawHeatmapEnabled = false;
    private final UiOverdrawHeatmapPass uiOverdrawHeatmap = new UiOverdrawHeatmapPass();
    private final PhotosensitiveSafetyPass flashLimiter = new PhotosensitiveSafetyPass();
    private double lastRenderSeconds;
    private boolean initialized = false;

    /**
     * Creates a new {@code GameRuntimeCoordinator} instance.
     */
    public GameRuntimeCoordinator() {
    }

    /**
     * Creates a new {@code GameRuntimeCoordinator} instance.
     *
     * @param autoStartMainMenu the autoStartMainMenu argument
     */
    public GameRuntimeCoordinator(boolean autoStartMainMenu) {
        this.autoStartMainMenu = autoStartMainMenu;
    }

    @Override
    public void init(EngineApplication app, boolean glEnabled) {
        this.app = Objects.requireNonNull(app, "app must not be null");
        this.api = app.getApi();
        this.glEnabled = glEnabled;

        Path projectRoot = api.getConfig().projectDir().toAbsolutePath().normalize();
        ResourceProvider resourceProvider = api.getService(ResourceProvider.class);
        this.textureManager = new TextureManager(api.getLogger(), projectRoot);
        this.textureManager.setResourceProvider(resourceProvider);
        LowMemoryProfile lowMemory = api.getService(LowMemoryProfile.class);
        if (lowMemory != null) {
            textureManager.setMaxTextureDimension(lowMemory.maxTextureDimension());
            textureManager.setMaxMemoryBudgetBytes(lowMemory.textureCacheBytes());
        }
        this.fontManager = new FontManager(projectRoot.resolve("assets/fonts"), true)
                .setResourceProvider(resourceProvider);
        this.animationEngine = new AnimationEngine();
        this.transitionManager = new TransitionManager();
        this.lipSyncAnalyzer = new LipSyncAnalyzer();
        this.ttsService = new TextToSpeechService();
        this.ttsService.setOsCommandExecutionEnabled(!api.getConfig().headless());
        this.colorBlindnessFilter = new ColorBlindnessFilter();
        this.keybindingRemapper = createDefaultKeybindingRemapper();

        this.screenManager = new ScreenManager();
        this.screenManager.setFocusNarrator(new FocusSpeechNarrator(screenManager, ttsService::speak));
        this.screenManager.registerScreen(new SafeAreaMaskScreen());
        this.screenManager.setLogicalSize(api.getConfig().logicalWidth(), api.getConfig().logicalHeight());
        this.glyphResolver = new ActionGlyphResolver(GamepadHintScreen.padActions())
                .setKeybindings(keybindingRemapper);
        this.screenManager.setActionGlyphResolver(glyphResolver);

        VJavaAst.ProjectAst projectAst = loadProjectAst(projectRoot);
        if (projectAst.descriptor() != null) {
            api.setProjectDescriptor(projectAst.descriptor());
        }

        SceneGraph sceneGraph = app.getSceneGraph();
        this.overlaySceneGraph = sceneGraph;
        SceneController sceneController = new SceneController(
                sceneGraph, textureManager, api.getLogger(), projectRoot, glEnabled
        );
        sceneController.setCanvasSize(api.getConfig().logicalWidth(), api.getConfig().logicalHeight());
        sceneController.setTransitionListener((context, expr) -> handleSceneTransition(expr));

        api.registerService(de.swfdtf.graphics.stage3d.Stage3DMeshes.class,
                new de.swfdtf.parser.Stage3DMeshLoader(api));

        if (glEnabled && app.getActivePipeline() instanceof RenderPipeline2D pipeline2D) {
            stageBackdrop = new de.swfdtf.graphics.stage3d.render.Stage3DBackdrop(
                    () -> session.getRuntime().getStage3d(), de.swfdtf.graphics.stage3d.LwjglGl3::new,
                    new de.swfdtf.graphics.stage3d.render.ProjectStage3DAssets(projectRoot, resourceProvider),
                    api::logWarn);
            stageBackdrop.setHotReload(api.getConfig().isStudioMode());
            pipeline2D.setBackdrop(stageBackdrop);
        }

        Path savesDir = projectRoot.resolve("saves");
        // Vor allem, was am Projekt scheitern kann: die Laufmarke (#1985).
        String previousCrash = markRunning(savesDir);
        try {
            this.session = new ScriptSession(projectAst, api, sceneController, savesDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize ScriptSession: " + ex.getMessage(), ex);
        }
        if (resourceProvider instanceof CompiledGameJar gameJar) {
            session.getRuntime().setPrecompiledBlocks(gameJar.blocks());
        }
        PrecompiledGame.install(session.getRuntime(), resourceProvider);
        this.autoSaveScheduler = new AutoSaveScheduler(
                session.getSaveManager(),
                () -> this.session != null
                        ? this.session.createSaveSlotData("auto_pending", "Auto Save", 0, 0, null)
                        : null
        );
        this.lastObservedRuntimeStatus = session.getRuntime().getStatus();
        this.screenManager.setLayoutLanguage(session.getLocalizationManager().getCurrentLanguage());
        session.getLocalizationManager().addLanguageChangeListener(screenManager::setLayoutLanguage);
        this.codexGlossaryManager = new CodexGlossaryManager(session.getPersistentState());
        this.chapterRegistry = new ChapterRegistry(session.getPersistentState());
        this.relationshipTracker = new RelationshipAffinityTracker(session.getStateStore());
        this.quoteBook = new QuoteBook(session.getPersistentState());

        this.audioEngine = new AudioEngine(
                projectRoot,
                session.getPreferencesState(),
                session.getLocalizationManager(),
                api.getLogger(),
                api.getConfig().headless()
        );
        this.audioEngine.setResourceProvider(resourceProvider);
        if (lowMemory != null) {
            audioEngine.setDecodedCacheBudgetBytes(lowMemory.audioCacheBytes());
        }
        this.audioEngine.setOriginalVoiceLanguage(
                session.getRuntime().getProjectAst().configValues().get("voiceLanguage"));
        this.audioEngine.init();
        this.session.getRuntime().setAudioBridge(this.audioEngine.createScriptAudioBridge());
        this.session.getRuntime().setGameErrorListener(this::showGameError);
        this.screenManager.setUiAudio(new SpatialUiAudioCueEngine(uiAudioTheme, audioEngine::playUiCue,
                api.getConfig().logicalWidth(), api.getConfig().logicalHeight()));

        DeviceTextScale deviceScale = api.getService(DeviceTextScale.class);
        if (deviceScale != null) {
            fontManager.setDeviceTextScale(deviceScale.factor());
        }
        applyPreferencesToSubsystems(session.getPreferencesState());
        registerCoreServices();
        buildAndRegisterScreens(previousCrash != null);
        this.gameDraw = new GameDrawing(screenManager, keybindingRemapper);

        if (api.getConfig().isStudioMode()) {
            attachStudioToolsIfPresent();
            startHotPatch();
            if (Files.isDirectory(projectRoot)) {
                scriptWatch3d = new Stage3DScriptWatch(projectRoot);
                fontWatch = createFontWatch(projectRoot);
            }
        }

        String startLabel = api.getConfig().startLabel();
        if (!startLabel.isEmpty()) {
            // #5286: Direktstart an einem Label (Run-Configuration der IDE) statt Hauptmenü
            session.start(startLabel);
        } else if (autoStartMainMenu && mainMenuScreen != null) {
            showPrimaryMainMenu();
        }

        if (previousCrash != null) {
            recovery = new CrashRecoveryPromptScreen(savesDir, session.getPreferencesState(),
                    new de.swfdtf.liveops.ModLibrary(projectRoot.resolve("mods")), screenManager, previousCrash);
            screenManager.registerScreen(recovery);
            screenManager.showScreen(recovery);
        }

        this.initialized = true;
    }

    // Nur im echten Spiel; Tests schalten die Erkennung mit -Dkagayaki.crashRecovery=true ein.
    private String markRunning(Path savesDir) {
        if (api.getConfig().isStudioMode()
                || api.getConfig().headless() && !Boolean.getBoolean("kagayaki.crashRecovery")) {
            return null;
        }
        try {
            String previous = CrashRecoveryPromptScreen.markRunning(savesDir);
            crashSaves = savesDir;
            return previous;
        } catch (IOException ex) {
            api.logWarn("Laufmarke nicht schreibbar: " + ex.getMessage());
            return null;
        }
    }

    private void showGameError(String message) {
        if (api.getConfig().isStudioMode() && toastOverlay != null) {
            toastOverlay.pushToast("Java", message);
        }
    }

    private void handleSceneTransition(String transitionExpr) {
        if (transitionExpr == null || transitionExpr.isBlank()) {
            return;
        }
        Transition transition;
        try {
            transition = Transition.parse(transitionExpr);
        } catch (IllegalArgumentException ex) {
            api.logWarn("Ignoring invalid transition expression '" + transitionExpr + "': " + ex.getMessage());
            return;
        }
        transitionManager.startTransition(transition);
    }

    private VJavaAst.ProjectAst loadProjectAst(Path projectRoot) {
        ResourceProvider provider = api.getService(ResourceProvider.class);
        if (provider instanceof CompiledGameJar gameJar) {
            return gameJar.project(projectRoot);
        }
        if (provider != null) {
            return ProjectScanner.scan(projectRoot, provider);
        }
        if (Files.isDirectory(projectRoot)) {
            return ProjectScanner.scan(projectRoot);
        }
        return new VJavaAst.ProjectAst(
                projectRoot,
                api.getProjectDescriptor(),
                java.util.List.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of()
        );
    }

    private void registerCoreServices() {
        api.registerService(TextureManager.class, textureManager);
        api.registerService(FontManager.class, fontManager);
        api.registerService(AudioEngine.class, audioEngine);
        api.registerService(AudioDuckingController.class, audioEngine.getDuckingController());
        api.registerService(AmbientCrossfadeMixer.class, audioEngine.getAmbientCrossfadeMixer());
        api.registerService(AudioCueRegistry.class, audioEngine.getCueRegistry());
        api.registerService(ClosedCaptionQueue.class, audioEngine.getClosedCaptionQueue());
        api.registerService(VoicePlaybackBookmark.class, audioEngine.getVoiceBookmark());
        api.registerService(LipSyncAnalyzer.class, lipSyncAnalyzer);
        api.registerService(TextToSpeechService.class, ttsService);
        api.registerService(AnimationEngine.class, animationEngine);
        api.registerService(TransitionManager.class, transitionManager);
        api.registerService(ScreenManager.class, screenManager);
        api.registerService(AutoSaveScheduler.class, autoSaveScheduler);
        api.registerService(KeybindingRemapper.class, keybindingRemapper);
        api.registerService(GamepadNavigationRouter.class, screenManager.getGamepadRouter());
        api.registerService(ColorBlindnessFilter.class, colorBlindnessFilter);
        api.registerService(ColorVisionSupport.class, colorVision);
        api.registerService(CodexGlossaryManager.class, codexGlossaryManager);
        api.registerService(ChapterRegistry.class, chapterRegistry);
        api.registerService(RelationshipAffinityTracker.class, relationshipTracker);
        api.registerService(QuoteBook.class, quoteBook);
    }

    private void buildAndRegisterScreens(boolean tolerant) {
        this.advScreen = new AdvDialogueScreen(session, screenManager, audioEngine, ttsService);
        this.nvlScreen = new NvlDialogueScreen(session);
        this.bubbleScreen = new BubbleDialogueScreen(session);
        this.quickMenuScreen = new QuickMenuScreen(session, screenManager);
        this.actionPill = new ActionPillScreen(session, screenManager);
        this.choiceMenuScreen = new ChoiceMenuScreen(session);
        this.choiceMenuScreen.setFontManager(fontManager);
        this.choiceMenuScreen.bindStatHintPreference(session.getPreferencesState());
        this.inputOverlayScreen = new InputOverlayScreen(session);
        this.mainMenuScreen = new MainMenuScreen(session, screenManager);
        this.saveLoadScreen = new SaveLoadScreen(session, screenManager);
        this.preferencesScreen = new PreferencesScreen(session, screenManager);
        this.preferencesScreen.setFontManager(fontManager);
        this.controlsScreen = new ControlsScreen(screenManager, keybindingRemapper);
        this.aboutScreen = new AboutScreen(session, screenManager);
        this.creditsScreen = new CreditsScreen(api.getConfig().projectDir().toAbsolutePath().normalize());
        this.historyLogScreen = new HistoryLogScreen(session, screenManager, audioEngine);
        this.galleryScreen = new GalleryScreen(session, screenManager);
        this.musicRoomScreen = new MusicRoomScreen(session, screenManager, audioEngine);
        this.endingsTreeScreen = new EndingsTreeScreen(session, screenManager);
        this.achievementsScreen = new AchievementsScreen(session, screenManager);
        this.toastOverlay = new NotificationToastOverlay(session, screenManager);
        this.closedCaptionOverlay = new ClosedCaptionOverlayScreen(audioEngine.getClosedCaptionQueue());
        this.actionPromptOverlay = new ActionPromptOverlayScreen();
        this.confirmationDialogScreen = new ConfirmationDialogScreen(screenManager);
        this.codexScreen = new CodexScreen(codexGlossaryManager, screenManager);
        this.codexScreen.bindViewState(
                new de.swfdtf.state.UiViewStateSerializer(session.getSaveManager().getSavesDir(), null));
        // #2797: assets/audio/codex/<sprache>/<eintrag>.ogg
        this.codexScreen.setPronunciation(id -> {
            String clip = "assets/audio/codex/" + session.getPreferencesState().getLanguage() + "/" + id + ".ogg";
            return java.nio.file.Files.isRegularFile(api.getConfig().projectDir().resolve(clip)) ? clip : null;
        }, audioEngine::voice);
        // #2754: Begriff und Zieleintrag je Sprache über codex.<id>.title und codex.<id>.target.
        this.advScreen.setGlossary(() -> {
            if (!Boolean.parseBoolean(session.getRuntime().getProjectAst().configValues().get("glossaryLinks"))) {
                return java.util.List.of();
            }
            var localization = session.getLocalizationManager();
            return codexGlossaryManager.listAll().stream()
                    .filter(entry -> codexGlossaryManager.isUnlocked(entry.id()))
                    .map(entry -> new InlineGlossaryLink.Term(
                            localization.translateUi("codex." + entry.id() + ".title", entry.title()),
                            localization.translateUi("codex." + entry.id() + ".target", entry.id())))
                    .toList();
        });
        this.chapterSelectScreen = new ChapterSelectScreen(chapterRegistry, session, screenManager);
        this.relationshipOverviewScreen = new RelationshipOverviewScreen(relationshipTracker, screenManager);
        this.quoteBookScreen = new QuoteBookScreen(quoteBook, screenManager);

        screenManager.setMotionMatrix(new MotionSensitivityMatrix(session.getPreferencesState()));

        this.gamepadHintScreen = new GamepadHintScreen();
        registerHidden(gamepadHintScreen);
        registerHidden(stageControls.debugScreen().keepUnscaled());
        registerHidden(advScreen);
        registerHidden(nvlScreen);
        registerHidden(bubbleScreen.keepUnscaled());
        registerHidden(quickMenuScreen);
        registerHidden(actionPill);
        registerHidden(choiceMenuScreen);
        registerHidden(inputOverlayScreen);
        registerHidden(mainMenuScreen);
        registerHidden(saveLoadScreen);
        registerHidden(preferencesScreen);
        registerHidden(controlsScreen);
        registerHidden(aboutScreen);
        registerHidden(creditsScreen);
        registerHidden(historyLogScreen);
        registerHidden(galleryScreen);
        registerHidden(musicRoomScreen);
        registerHidden(endingsTreeScreen);
        registerHidden(achievementsScreen);
        registerHidden(closedCaptionOverlay);
        registerHidden(actionPromptOverlay.keepUnscaled());
        registerHidden(confirmationDialogScreen);
        registerHidden(codexScreen);
        registerHidden(chapterSelectScreen);
        registerHidden(relationshipOverviewScreen);
        registerHidden(quoteBookScreen);
        screenManager.showScreen(toastOverlay);

        buildOverlays();
        buildExtras();
        buildComfort();

        // Register custom .vjava screen definitions
        skinStep(tolerant, () -> themeSheet.load(session.getRuntime().getProjectAst().configValues()));
        for (VJavaAst.ScreenDef def : session.getRuntime().getProjectAst().screens().values()) {
            skinStep(tolerant, () -> buildProjectScreen(def));
        }
    }

    // Nach einem Absturz darf ein defekter Projekt-Skin den Start nicht verhindern (#1985).
    private void skinStep(boolean tolerant, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException ex) {
            if (!tolerant) {
                throw ex;
            }
            api.logWarn("Projekt-Skin übersprungen: " + ex.getMessage());
        }
    }

    private void buildProjectScreen(VJavaAst.ScreenDef def) {
        Screen custom = ScreenAstBuilder.build(
                def, session.getRuntime(), action -> handleAstScreenAction(action), themeSheet);
        if ("template_save_screen".equals(def.name()) || "template_load_screen".equals(def.name())) {
            custom = wrapTemplateSaveLoadScreen(def, custom);
        }
        // .vjava-Screens sind mit festen Canvas-Koordinaten entworfen.
        registerHidden(custom.keepUnscaled());
        if (PERSISTENT_HUD_SCREEN.equals(def.name())) {
            screenManager.showScreen(custom);
        }
    }

    // Menüs, Mods, Audio (Kapitel 5, A11).
    private void buildExtras() {
        extras = new MenusModsAudio(session, api, screenManager, glEnabled, audioEngine, fontManager,
                keybindingRemapper, glyphResolver, advScreen);
        extras.voiceCommands(this::advanceCurrentDialogueMode, () -> screenManager.showScreen(mainMenuScreen));
        extras.captions(closedCaptionOverlay);
        extras.latency(audioEngine);
        extras.mods(api.getConfig().projectDir().toAbsolutePath().normalize(), mainMenuScreen);
        AriaLiveRegionManager live = new AriaLiveRegionManager((text, politeness) -> ttsService.speak(text));
        toastOverlay.setLiveRegions(live);
        api.registerService(AriaLiveRegionManager.class, live);
        extras.powerBadge(toastOverlay);
    }

    // Komfort-Overlays (Kapitel 5, A12).
    private void buildComfort() {
        comfort = new ComfortOverlays(new ComfortOverlays.Host(session, api, screenManager, textureManager,
                fontManager, codexGlossaryManager, chapterRegistry, quoteBook, toastOverlay, glEnabled,
                this::hideAllMainMenus), chordBindings());
        comfort.preferences(preferencesScreen);
        codexScreen.setExportAction(comfort::exportCodex);
        choiceMenuScreen.setChoiceListener(comfort::recordChoice);
        mainMenuScreen.setStarter(comfort::startGame);
    }

    // Zweitbelegung bei gehaltenem LB bzw. LT (#1990).
    private java.util.List<GamepadChordHintBar.Chord> chordBindings() {
        GamepadChordHintBar.Modifier lb = GamepadChordHintBar.Modifier.LB;
        GamepadChordHintBar.Modifier lt = GamepadChordHintBar.Modifier.LT;
        return java.util.List.of(
                new GamepadChordHintBar.Chord(lb, GLFW.GLFW_GAMEPAD_BUTTON_A, "Auto-Modus", () -> {
                    advScreen.toggleAuto();
                    toastOverlay.setAutoPillActive(advScreen.isAutoActive());
                }),
                new GamepadChordHintBar.Chord(lb, GLFW.GLFW_GAMEPAD_BUTTON_Y, "Notizblock",
                        () -> screenManager.showScreen(journal)),
                new GamepadChordHintBar.Chord(lb, GLFW.GLFW_GAMEPAD_BUTTON_X, "Schnell-Mixer",
                        () -> screenManager.showScreen(AudioBusQuickMixerHud.SCREEN_NAME)),
                new GamepadChordHintBar.Chord(lt, GLFW.GLFW_GAMEPAD_BUTTON_A, "Schnellspeichern", () -> {
                    try {
                        session.quickSave();
                        toastOverlay.pushToast("Quick Save", "Saved to Quick Slot");
                    } catch (IOException ex) {
                        api.logError("QuickSave failed: " + ex.getMessage());
                    }
                }),
                new GamepadChordHintBar.Chord(lt, GLFW.GLFW_GAMEPAD_BUTTON_Y, "Codex",
                        () -> screenManager.showScreen(codexScreen)),
                new GamepadChordHintBar.Chord(lt, GLFW.GLFW_GAMEPAD_BUTTON_X, "Foto-Modus",
                        () -> screenManager.showScreen(photoHud)));
    }

    // HUD und Overlays (Kapitel 5, A10).
    private void buildOverlays() {
        float width = api.getConfig().logicalWidth();
        float height = api.getConfig().logicalHeight();
        haptics = new HapticUiBoundaryFeedback(() -> session.getPreferencesState().isUiRumble());
        screenManager.setHaptics(haptics);
        api.registerService(HapticUiBoundaryFeedback.class, haptics);
        // Eigene Uhr: die Engine-Uhr anzuhalten, hielte auch die Oberfläche an; das Spiel friert update() ein.
        photoHud = new PhotoModeHudScreen(new PhotoModeController(new GameClock()), screenManager);
        api.registerService(PhotoModeHudScreen.class, photoHud);
        registerHidden(photoHud);
        telemetryHud = new TelemetryCornerHud(textureManager::getCurrentMemoryBytes, width, height);
        registerHidden(telemetryHud);
        journal = new PlayerJournalScratchpad(session, screenManager);
        registerHidden(journal);
        java.util.Map<String, String> config = session.getRuntime().getProjectAst().configValues();
        fontManager.setLineBreakRules("keep-all".equalsIgnoreCase(configText(config, "ko.wordBreak")),
                "loose".equalsIgnoreCase(configText(config, "kinsoku")));
        fontManager.setParagraphLayout("optimal".equalsIgnoreCase(configText(config, "textWrap")),
                "justify".equalsIgnoreCase(configText(config, "textAlign")));
        fontManager.setOpticalMarginAlignment("true".equalsIgnoreCase(configText(config, "opticalMarginAlignment")));
        // #2664: config opticalFamily.<Name> = "klein.ttf, text.ttf, titel.ttf"
        for (String key : config.keySet()) {
            if (key.startsWith("opticalFamily.")) {
                String[] cuts = configText(config, key).split(",");
                if (cuts.length == 3) {
                    fontManager.registerOpticalFamily(key.substring("opticalFamily.".length()),
                            cuts[0], cuts[1], cuts[2]);
                }
            }
        }
        fontManager.setScriptTypographyProfile(de.swfdtf.graphics.ScriptTypographyProfile.parse(
                configText(config, "scriptLineHeight"), configText(config, "scriptTracking")));
        de.swfdtf.graphics.StyledTextLayout.TypewriterController.setPauseSource(() -> {
            String own = configText(config,
                    "typewriterPunctuationPauses." + session.getPreferencesState().getLanguage());
            return de.swfdtf.graphics.StyledTextLayout.PunctuationPauses.parse(
                    own.isEmpty() ? configText(config, "typewriterPunctuationPauses") : own);
        });
        de.swfdtf.graphics.StyledTextLayout.TypewriterController.setRevealUnitSource(() -> {
            String own = configText(config, "typewriterReveal." + session.getPreferencesState().getLanguage());
            String unit = (own.isEmpty() ? configText(config, "typewriterReveal") : own).toLowerCase(Locale.ROOT);
            var units = de.swfdtf.graphics.StyledTextLayout.TypewriterController.RevealUnit.values();
            return java.util.Arrays.stream(units).filter(u -> u.name().toLowerCase(Locale.ROOT).equals(unit))
                    .findFirst().orElse(units[0]);
        });
        if (api.getConfig().isStudioMode() || "true".equalsIgnoreCase(configText(config, "dev_console"))) {
            if (devConsole == null) {
                devConsole = new QuakeStyleDevConsole(screenManager, () -> session.getStateStore(), api.getLogger());
            }
            registerHidden(devConsole);
        }
        if (api.getConfig().isStudioMode()) {
            pipette = new StudioThemePipetteTool(screenManager);
            api.registerService(StudioThemePipetteTool.class, pipette);
            registerHidden(pipette);
        }
        String seconds = configText(config, "attract_seconds");
        attractOverlay = null;
        if (!seconds.isEmpty()) {
            try {
                attractOverlay = new IdleAttractDemoOverlay(screenManager, Double.parseDouble(seconds),
                        this::attractSlides);
                registerHidden(attractOverlay);
            } catch (IllegalArgumentException ex) {
                api.logWarn("config attract_seconds ungültig: " + seconds);
            }
        }
    }

    private static String configText(java.util.Map<String, String> config, String key) {
        String value = config.get(key);
        if (value == null) {
            return "";
        }
        String text = value.trim();
        return text.length() > 1 && text.startsWith("\"") && text.endsWith("\"")
                ? text.substring(1, text.length() - 1) : text;
    }

    // Freigeschaltete Galeriebilder, dann die Demo-Sätze aus `config: attract_text` (mit | getrennt).
    private List<IdleAttractDemoOverlay.Slide> attractSlides() {
        List<IdleAttractDemoOverlay.Slide> slides = new ArrayList<>();
        for (GalleryManager.GalleryEntry entry : session.getGalleryManager().getUnlockedEntries()) {
            slides.add(new IdleAttractDemoOverlay.Slide(entry.variationPaths().isEmpty()
                    ? entry.thumbnailPath() : entry.variationPaths().get(0), entry.title()));
        }
        for (String line : configText(session.getRuntime().getProjectAst().configValues(), "attract_text")
                .split("\\|")) {
            if (!line.isBlank()) {
                slides.add(new IdleAttractDemoOverlay.Slide("", line.strip()));
            }
        }
        if (slides.isEmpty()) {
            slides.add(new IdleAttractDemoOverlay.Slide("", api.getProjectDescriptor().getTitle()));
        }
        return slides;
    }

    private Screen wrapTemplateSaveLoadScreen(VJavaAst.ScreenDef def, Screen base) {
        boolean saveMode = "template_save_screen".equals(def.name());
        java.util.List<TextButton> slotButtons = new java.util.ArrayList<>();
        VBox targetVBox = findFirstVBox(base.getRoot());
        for (int i = 1; i <= 4; i++) {
            final int slotNum = i;
            final String slotId = "slot_" + i;
            TextButton btn = UiMediaSupport.createActionButton("Slot " + i + " — Leer", 340.0f, 36.0f, () -> { });
            slotButtons.add(btn);
            if (targetVBox != null) {
                targetVBox.addChild(btn);
            } else if (base.getRoot() != null) {
                base.getRoot().addChild(btn);
            }
        }
        Screen wrapped = new Screen(base.getName(), base.getZOrder(), base.isModal()) {
            @Override
            public void onShow() {
                refreshTemplateSlotButtons(slotButtons, saveMode);
            }
        };
        wrapped.setRoot(base.getRoot());
        for (Screen.KeyBinding kb : base.getKeyBindings()) {
            wrapped.addKeyBinding(kb.glfwKey(), kb.requiredModsMask(), kb.action());
        }
        refreshTemplateSlotButtons(slotButtons, saveMode);
        return wrapped;
    }

    private void refreshTemplateSlotButtons(java.util.List<TextButton> slotButtons, boolean saveMode) {
        for (int i = 0; i < slotButtons.size(); i++) {
            final int slotNum = i + 1;
            final String slotId = "slot_" + slotNum;
            TextButton btn = slotButtons.get(i);
            boolean exists = session.getSaveManager().slotExists(slotId);
            String slotLabel = "Slot " + slotNum + " — Leer";
            if (exists) {
                SaveSlotData.SaveMetadata meta = null;
                try {
                    meta = session.getSaveManager().readSlotMetadata(slotId).orElse(null);
                } catch (IOException ignored) {
                }
                String name = meta != null && meta.customName() != null && !meta.customName().isBlank()
                        ? meta.customName()
                        : "Belegt";
                slotLabel = "Slot " + slotNum + " — " + name;
            }
            btn.setText(slotLabel);
            btn.setEnabled(saveMode || exists);
            btn.setOnClick(() -> {
                try {
                    if (saveMode) {
                        session.saveToSlot(slotId, "Slot " + slotNum, 0, 0, null);
                        refreshTemplateSlotButtons(slotButtons, true);
                    } else if (session.getSaveManager().slotExists(slotId)) {
                        session.loadFromSlot(slotId);
                        screenManager.hideScreen("template_load_screen");
                        screenManager.hideScreen(MainMenuScreen.SCREEN_NAME);
                    }
                } catch (IOException ex) {
                    api.logError("Template slot action failed: " + ex.getMessage());
                }
            });
        }
    }

    private static VBox findFirstVBox(UiNode node) {
        if (node == null) {
            return null;
        }
        if (node instanceof VBox box) {
            return box;
        }
        for (UiNode child : node.getChildren()) {
            VBox found = findFirstVBox(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void registerHidden(Screen screen) {
        if (screen != null) {
            screen.setVisible(false);
            screenManager.registerScreen(screen);
        }
    }

    // #2795: per Reflexion, weil Standalone-Spiele die Werkzeuge weglassen dürfen.
    private Runnable createFontWatch(Path projectRoot) {
        try {
            return (Runnable) Class.forName("de.swfdtf.tools.HotFontWatcher")
                    .getConstructor(Path.class, FontManager.class).newInstance(projectRoot, fontManager);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    private void attachStudioToolsIfPresent() {
        for (String tool : List.of("de.swfdtf.tools.LocReviewWorkspace", "de.swfdtf.tools.VJavaEditorScreen")) {
            try {
                Object screen = Class.forName(tool)
                        .getConstructor(ScriptSession.class, ScreenManager.class).newInstance(session, screenManager);
                if (screen instanceof Screen s) {
                    registerHidden(s);
                }
            } catch (ReflectiveOperationException ignored) {
                // Standalone build excludes tools if desired
            }
        }

        try {
            Class<?> directorClass = Class.forName(LIVE_DIRECTOR_CLASS);
            Object directorObj = directorClass.getConstructor(ScriptSession.class, ScreenManager.class)
                    .newInstance(session, screenManager);
            if (directorObj instanceof Screen s) {
                s.setVisible(false);
                screenManager.registerScreen(s);
                liveDirectorScreen = s;
                api.registerService(Screen.class, s);
            }
        } catch (ReflectiveOperationException ignored) {
            // Standalone build excludes tools if desired
        }

        try {
            Class<?> inspClass = Class.forName(DEVELOPER_INSPECTORS_CLASS);
            Object inspObj = inspClass.getConstructor(ScriptSession.class, ScreenManager.class)
                    .newInstance(session, screenManager);
            if (inspObj instanceof Screen s) {
                s.setVisible(true);
                screenManager.registerScreen(s);
                developerInspectorsScreen = s;
                if (liveDirectorScreen != null) {
                    try {
                        inspClass.getMethod("setLinkedDirector", Class.forName(LIVE_DIRECTOR_CLASS))
                                .invoke(s, liveDirectorScreen);
                    } catch (ReflectiveOperationException ignored) {
                    }
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    /**
     * Dispatches a declarative screen action expression ({@code Start()}, {@code ShowMenu(...)},
     * {@code Jump(...)}, {@code QuickSave()}, {@code QuickLoad()}, {@code Return()}, {@code Quit()}).
     *
     * @param action action expression string (nullable)
     */
    public void dispatchScreenAction(String action) {
        handleAstScreenAction(action);
    }

    private void handleAstScreenAction(String action) {
        if (action == null || action.isBlank()) {
            return;
        }
        String trimmed = action.trim();
        if (trimmed.startsWith("jump:")) {
            session.getRuntime().jumpToLabel(trimmed.substring("jump:".length()).trim());
        } else if (trimmed.startsWith("show_screen:")) {
            screenManager.showScreen(trimmed.substring("show_screen:".length()).trim());
        } else if (trimmed.startsWith("hide_screen:")) {
            screenManager.hideScreen(trimmed.substring("hide_screen:".length()).trim());
        } else if ("start".equalsIgnoreCase(trimmed) || "Start()".equalsIgnoreCase(trimmed)) {
            hideAllMainMenus();
            comfort.startGame();
        } else if ("quit".equalsIgnoreCase(trimmed) || "Quit()".equalsIgnoreCase(trimmed)) {
            api.requestQuit();
        } else if ("QuickSave()".equalsIgnoreCase(trimmed)) {
            try {
                session.quickSave();
                toastOverlay.pushToast("Quick Save", "Saved to Quick Slot");
            } catch (IOException ex) {
                api.logError("QuickSave failed: " + ex.getMessage());
            }
        } else if ("QuickLoad()".equalsIgnoreCase(trimmed)) {
            try {
                if (session.getSaveManager().slotExists("quick")) {
                    session.quickLoad();
                    toastOverlay.pushToast("Quick Load", "Loaded Quick Slot");
                }
            } catch (IOException ex) {
                api.logError("QuickLoad failed: " + ex.getMessage());
            }
        } else {
            String targetArg = extractQuotedScreenArg(trimmed);
            if (trimmed.startsWith("Jump(") && targetArg != null) {
                hideAllMainMenus();
                session.getRuntime().jumpToLabel(targetArg);
            } else if (trimmed.startsWith("ShowMenu(") && targetArg != null) {
                String resolved = resolveBuiltinScreenAlias(targetArg);
                screenManager.showScreen(resolved);
            } else if (trimmed.startsWith("StickerPicker(") && targetArg != null) {
                comfort.pickSticker(targetArg);
            } else if (trimmed.startsWith("SetTheme(") && targetArg != null) {
                themeSheet.activate(targetArg);
            } else if (trimmed.startsWith("Hide(") && targetArg != null) {
                screenManager.hideScreen(resolveBuiltinScreenAlias(targetArg));
            } else if ("Return()".equalsIgnoreCase(trimmed)) {
                Screen topModal = screenManager.getTopModalScreen();
                if (topModal != null && !MainMenuScreen.SCREEN_NAME.equals(topModal.getName())) {
                    screenManager.hideScreen(topModal.getName());
                }
            } else if (session.getRuntime().hasGameCode() && trimmed.endsWith(")")) {
                try {
                    session.getRuntime().runExpression(trimmed);
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    api.logWarn("Screen action '" + trimmed + "' failed: " + ex.getMessage());
                }
            }
        }
    }

    private static String extractQuotedScreenArg(String expr) {
        int first = expr.indexOf('"');
        int last = expr.lastIndexOf('"');
        if (first >= 0 && last > first) {
            return expr.substring(first + 1, last).trim();
        }
        return null;
    }

    private static String resolveBuiltinScreenAlias(String screenName) {
        return switch (screenName) {
            case "save_screen", "load_screen" -> SaveLoadScreen.SCREEN_NAME;
            case "preferences_screen" -> PreferencesScreen.SCREEN_NAME;
            default -> screenName;
        };
    }

    /**
     * Resolves which main menu screen leads ({@code MainMenuScreen.SCREEN_NAME} or a custom
     * {@code .vjava} screen such as {@code template_main_menu}) according to
     * {@link de.swfdtf.core.ProjectDescriptor#isUseCustomMainMenuScreen()} ({@code #0341}).
     *
     * @return leading main menu screen identifier
     */
    public String resolvePrimaryMainMenuScreenName() {
        de.swfdtf.core.ProjectDescriptor desc = api != null ? api.getProjectDescriptor() : null;
        if (desc != null && desc.isUseCustomMainMenuScreen() && screenManager != null) {
            String configured = desc.getCustomMainMenuScreenName();
            if (screenManager.getScreen(configured) != null) {
                return configured;
            }
            if (screenManager.getScreen("template_main_menu") != null) {
                return "template_main_menu";
            }
            if (screenManager.getScreen("main_menu") != null) {
                return "main_menu";
            }
        }
        return MainMenuScreen.SCREEN_NAME;
    }

    /**
     * Displays the leading main menu screen while ensuring any alternative built-in or custom
     * main menu screen stays hidden so both never overlap ({@code #0341}).
     */
    public void showPrimaryMainMenu() {
        if (screenManager == null) {
            return;
        }
        String primary = resolvePrimaryMainMenuScreenName();
        hideAllMainMenus();
        screenManager.showScreen(primary);
    }

    /**
     * Toggles live between the built-in Dark Slate main menu and custom {@code .vjava}
     * {@code template_main_menu} without double overlap ({@code #0341}).
     *
     * @param useCustom {@code true} to let custom {@code .vjava} main menu lead
     */
    public void setUseCustomMainMenuScreen(boolean useCustom) {
        if (api != null && api.getProjectDescriptor() != null) {
            api.getProjectDescriptor().setUseCustomMainMenuScreen(useCustom);
        }
        if (screenManager == null) {
            return;
        }
        boolean anyMenuVisible = isMainMenuCurrentlyVisible();
        if (anyMenuVisible) {
            showPrimaryMainMenu();
        }
    }

    private void hideAllMainMenus() {
        if (screenManager == null) {
            return;
        }
        screenManager.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        screenManager.hideScreenImmediate("template_main_menu");
        screenManager.hideScreenImmediate("main_menu");
        de.swfdtf.core.ProjectDescriptor desc = api != null ? api.getProjectDescriptor() : null;
        if (desc != null) {
            screenManager.hideScreenImmediate(desc.getCustomMainMenuScreenName());
        }
    }

    private boolean isMainMenuCurrentlyVisible() {
        Screen builtin = screenManager.getScreen(MainMenuScreen.SCREEN_NAME);
        Screen tmpl = screenManager.getScreen("template_main_menu");
        Screen customMain = screenManager.getScreen("main_menu");
        de.swfdtf.core.ProjectDescriptor desc = api != null ? api.getProjectDescriptor() : null;
        Screen configured = desc != null ? screenManager.getScreen(desc.getCustomMainMenuScreenName()) : null;
        return (builtin != null && builtin.isVisible())
                || (tmpl != null && tmpl.isVisible())
                || (customMain != null && customMain.isVisible())
                || (configured != null && configured.isVisible());
    }

    @Override
    public void setPlatformOverlayOpen(boolean open) {
        if (advScreen != null) {
            advScreen.setAutoSuspended(open);
        }
        if (open && overlaySceneGraph != null) {
            for (SceneLayer layer : overlaySceneGraph.getLayersSorted()) {
                layer.getNodes().forEach(this::pauseVideos);
            }
        } else if (!open) {
            overlayPausedVideos.forEach(VideoPlayer::resume);
            overlayPausedVideos.clear();
        }
    }

    private void pauseVideos(SceneNode node) {
        if (node instanceof MovieSprite movie && movie.getVideoPlayer().isPlaying()) {
            movie.getVideoPlayer().pause();
            overlayPausedVideos.add(movie.getVideoPlayer());
        }
        node.getChildren().forEach(this::pauseVideos);
    }

    @Override
    public void update(double dt, InputManager input) {
        if (!initialized) {
            return;
        }
        try {
            updateFrame(dt, input);
        } catch (RuntimeException | Error ex) {
            noteCrash(ex);
            throw ex;
        }
    }

    private void noteCrash(Throwable error) {
        if (crashSaves != null) {
            crashed = true;
            CrashRecoveryPromptScreen.markCrashed(crashSaves, error);
        }
    }

    private void updateFrame(double dt, InputManager input) {
        applyStylePatches();
        applyDisplaySettings(input);
        if (fontWatch != null) {
            fontWatch.run();
        }
        if (scriptWatch3d != null && scriptWatch3d.poll(dt)) {
            api.requestLiveReload();
        }
        extras.update(dt, input);
        // Ohne Fensterfokus (#2000) stehen auch die Uhren der Screens (dt = 0).
        if (comfort.focusPaused(input)) {
            screenManager.update(0.0, input);
            return;
        }
        // Foto-Modus und Minispiel frieren das Spiel ein; nur die Oberfläche läuft weiter.
        if (simulationPaused || extras.paused() || photoHud != null && photoHud.isVisible()) {
            if (input != null) {
                input.setCursorCaptured(false);
            }
            screenManager.update(dt, input);
            return;
        }
        boolean stirred = attractOverlay != null && input != null && attractOverlay.activity(input);
        stageControls.apply(session.getRuntime(), input, screenManager,
                screenManager.isModalActive() || mainMenuScreen.isVisible(), mainMenuScreen.isVisible());
        session.update(dt);
        if (autoSaveScheduler != null && autoSaveScheduler.isEnabled()) {
            ScriptRuntime.Status currentStatus = session.getRuntime().getStatus();
            try {
                if (currentStatus == ScriptRuntime.Status.WAITING_MENU
                        && lastObservedRuntimeStatus != ScriptRuntime.Status.WAITING_MENU) {
                    autoSaveScheduler.forceSave();
                } else {
                    autoSaveScheduler.update(dt);
                }
            } catch (UncheckedIOException ex) {
                api.logWarn("Auto-save skipped due to I/O error: " + ex.getMessage());
            }
            lastObservedRuntimeStatus = currentStatus;
        }
        audioEngine.update(dt);
        animationEngine.update(dt);
        transitionManager.update(dt);
        ObjectMotionController.MotionInput motionInput = (input != null && !screenManager.isModalActive())
                ? extractMotionInput(input)
                : ObjectMotionController.MotionInput.NONE;
        session.getSceneController().updateMotion(dt, motionInput);
        lipSyncAnalyzer.setAvOffsetSeconds(session.getPreferencesState().getAvOffsetMillis() / 1000.0);
        lipSyncAnalyzer.update(audioEngine, dt);
        if (glEnabled) {
            audioEngine.feed(audioReactive, dt);
            ShaderProgram.setAudioUniforms(audioReactive.bass(), audioReactive.rms(), audioReactive.beat());
        }

        // Vor den Kurzbefehlen: was ein @Draw-Zeichner nimmt, schaltet nicht auch den Dialog weiter.
        boolean playing = !isMainMenuCurrentlyVisible()
                && session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED;
        gameDraw.update(session.getRuntime(), input, playing, api.getConfig().logicalWidth(),
                api.getConfig().logicalHeight());
        screenManager.consume(gameDraw.consumedKeys(), gameDraw.consumedActions());
        stageControls.setConfirmTaken(gameDraw.consumedActions().contains("confirm"));

        if (input != null) {
            handleGlobalShortcuts(input);
            handleGamepadShortcuts(input);
        }

        if (collisionDebugOverlayEnabled) {
            syncCollisionDebugOverlay();
        }
        syncDialogueAndOverlayScreens();
        if (closedCaptionOverlay != null) {
            closedCaptionOverlay.syncFromQueue();
        }
        syncActionPromptOverlay();
        syncGamepadHint(input);
        stageControls.draw(session.getRuntime(), app.getSceneGraph(), api.getConfig().logicalWidth(),
                api.getConfig().logicalHeight());
        comfort.update(!isMainMenuCurrentlyVisible());
        screenManager.update(dt, input);
        if (attractOverlay != null) {
            Screen top = screenManager.getTopModalScreen();
            attractOverlay.advance(dt, stirred, isMainMenuCurrentlyVisible()
                    && (top == null || top == mainMenuScreen
                            || top.getName().equals(resolvePrimaryMainMenuScreenName())));
        }
        updateSwitchScanner(dt, input);
        updateGazeDwell(dt, input);
        // 2D-@OnClick: nur ein Klick, den weder die Oberflaeche noch ein Zeichner genommen hat.
        if (playing && gameDraw.clickStarted() && !screenManager.lastPressHandled()
                && !screenManager.isModalActive() && !session.getRuntime().getStage3d().active()) {
            session.getRuntime().clickSprite((float) input.getLogicalMouseX(), (float) input.getLogicalMouseY(),
                    api.getConfig().logicalWidth(), api.getConfig().logicalHeight());
        }
        if (stageControls.read(session.getRuntime(), input, keybindingRemapper, dt,
                screenManager.isModalActive() || mainMenuScreen.isVisible(), screenManager.lastPressHandled(),
                api.getConfig().logicalWidth(), api.getConfig().logicalHeight())) {
            advanceCurrentDialogueMode();
        }
    }

    // Ein-Tasten-Bedienung (#1881): die Weiter-Taste wird zur einzigen Scan-Taste.
    private void updateSwitchScanner(double dt, InputManager input) {
        double seconds = session.getPreferencesState().getSwitchScanSeconds();
        if (seconds != switchScanSeconds) {
            if (switchScanner != null) {
                switchScanner.close();
                switchScanner = null;
            }
            switchScanSeconds = seconds;
            if (seconds > 0.0) {
                switchScanner = new SwitchScanningNavigator(screenManager,
                        keybindingRemapper.getKeyCode("Advance").orElse(GLFW.GLFW_KEY_SPACE), seconds);
            }
        }
        if (switchScanner != null && input != null) {
            switchScanner.update(dt, input);
        }
    }

    private GazeDwellInputAdapter gazeDwell;
    private int frameWidth;
    private int frameHeight;
    private UiStyleHotPatchBridge hotPatch;

    // Verweil-Klick (#1954): die Maus dient als Kopf-Maus, ein Eye-Tracker speist den Adapter direkt.
    private void updateGazeDwell(double dt, InputManager input) {
        double seconds = session.getPreferencesState().getDwellClickSeconds();
        if (seconds <= 0.0) {
            if (gazeDwell != null) {
                screenManager.hideScreenImmediate(gazeDwell.indicator().getName());
                gazeDwell = null;
            }
            return;
        }
        if (gazeDwell == null) {
            gazeDwell = new GazeDwellInputAdapter(screenManager, seconds);
            screenManager.showScreen(gazeDwell.indicator());
            api.registerService(GazeDwellInputAdapter.class, gazeDwell);
        }
        gazeDwell.setDwellSeconds(seconds);
        if (input != null && !input.isCursorCaptured()) {
            gazeDwell.sample((float) input.getLogicalMouseX(), (float) input.getLogicalMouseY(), dt);
        }
    }

    /**
     * Meldet die Framebuffer-Größe, nach der sich Geräteprofil und Mindestschrift richten ({@code #1958}).
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    public void setFrameSize(int width, int height) {
        this.frameWidth = width;
        this.frameHeight = height;
    }

    // Skalierung (#1960), Geräteprofil (#1958) und Kontur-Skin (#1956) aus den Einstellungen.
    private void applyDisplaySettings(InputManager input) {
        PreferencesState prefs = session.getPreferencesState();
        WireframeAccessibilitySkin.setActive(prefs.isWireframeSkin());
        // Erst nach dem Loslassen, sonst liefe der Regler beim Ziehen unter dem Zeiger weg.
        if (input != null && input.isMouseButtonDown(0)) {
            return;
        }
        float width = api.getConfig().logicalWidth();
        float height = api.getConfig().logicalHeight();
        int fbWidth = frameWidth > 0 ? frameWidth : (int) width;
        int fbHeight = frameHeight > 0 ? frameHeight : (int) height;
        DeviceSafeAreaProfiles.apply(DeviceSafeAreaProfiles.resolve(prefs.getDeviceProfile(), fbWidth, fbHeight),
                prefs.getUiScale(), screenManager, fontManager, width, height, fbWidth, fbHeight);
    }

    private void startHotPatch() {
        try {
            hotPatch = new UiStyleHotPatchBridge(glEnabled ? GLFW::glfwPostEmptyEvent : () -> { });
            api.registerService(UiStyleHotPatchBridge.class, hotPatch);
        } catch (IOException ex) {
            api.logWarn("Live-Style-Brücke nicht verfügbar: " + ex.getMessage());
        }
    }

    // Vom Studio geschickte Stil-Änderungen ohne Neuaufbau übernehmen (#1937).
    private void applyStylePatches() {
        if (hotPatch != null) {
            hotPatch.applyPending(screenManager.getVisibleScreensSorted().stream().map(Screen::getRoot)
                    .filter(java.util.Objects::nonNull).toList(), themeSheet);
        }
    }

    private ObjectMotionController.MotionInput extractMotionInput(InputManager input) {
        float axisX = input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X);
        float axisY = input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y);
        int quickSaveKey = keybindingRemapper.getKeyCode("QuickSave").orElse(GLFW.GLFW_KEY_S);
        int autoKey = keybindingRemapper.getKeyCode("Auto").orElse(GLFW.GLFW_KEY_A);
        int rightKey = keybindingRemapper.getKeyCode("Right").orElse(GLFW.GLFW_KEY_D);

        boolean up = keybindingRemapper.isActionDown("Up", input) || axisY < 0.0f;
        boolean down = keybindingRemapper.isActionDown("Down", input)
                || (quickSaveKey == GLFW.GLFW_KEY_S && input.isKeyDown(GLFW.GLFW_KEY_S))
                || axisY > 0.0f;
        boolean left = keybindingRemapper.isActionDown("Left", input)
                || (autoKey == GLFW.GLFW_KEY_A && input.isKeyDown(GLFW.GLFW_KEY_A))
                || axisX < 0.0f;
        boolean right = keybindingRemapper.isActionDown("Right", input)
                || (rightKey == GLFW.GLFW_KEY_D && input.isKeyDown(GLFW.GLFW_KEY_RIGHT))
                || axisX > 0.0f;
        int jumpKey = keybindingRemapper.getKeyCode("Jump").orElse(GLFW.GLFW_KEY_UP);
        int upKey = keybindingRemapper.getKeyCode("Up").orElse(GLFW.GLFW_KEY_W);
        boolean jump = input.wasKeyJustPressed(jumpKey)
                || input.wasKeyJustPressed(upKey)
                || input.wasKeyJustPressed(GLFW.GLFW_KEY_SPACE);
        // on_interact: Flanke der Aktion "Interact" (Standard E, umbelegbar), P0-Welle 9b (#2427).
        int interactKey = keybindingRemapper.getKeyCode("Interact").orElse(GLFW.GLFW_KEY_E);
        boolean interact = input.wasKeyJustPressed(interactKey);
        return new ObjectMotionController.MotionInput(up, down, left, right, jump, 0.0f, 0.0f, false, interact);
    }

    void toggleLocaleCurtain() {
        if (screenManager.getScreen(LocaleSplitCurtain.SCREEN_NAME) instanceof LocaleSplitCurtain open
                && open.isVisible()) {
            screenManager.hideScreen(LocaleSplitCurtain.SCREEN_NAME);
            return;
        }
        var localization = session.getLocalizationManager();
        String target = localization.getAvailableLanguages().stream()
                .filter(language -> !language.equalsIgnoreCase(localization.getCurrentLanguage())
                        && !language.equalsIgnoreCase(localization.getDefaultLanguage()))
                .sorted().findFirst().orElse(localization.getDefaultLanguage());
        screenManager.registerScreen(new LocaleSplitCurtain(screenManager::getVisibleScreensSorted, text -> {
            var prompt = session.getRuntime().getActiveDialogue();
            String lineId = prompt != null && text.equals(prompt.interpolatedText()) ? prompt.lineId() : null;
            return localization.translateDialogueTo(target, lineId, text);
        }));
        screenManager.showScreen(LocaleSplitCurtain.SCREEN_NAME);
    }

    void toggleLqaInspector() {
        if (screenManager.getScreen(LqaInspectorOverlay.SCREEN_NAME) instanceof LqaInspectorOverlay open
                && open.isVisible()) {
            screenManager.hideScreen(LqaInspectorOverlay.SCREEN_NAME);
            return;
        }
        LqaInspectorOverlay overlay =
                new LqaInspectorOverlay(api.getConfig().projectDir().toAbsolutePath().normalize());
        List<Screen> shown = screenManager.getVisibleScreensSorted();
        screenManager.registerScreen(overlay);
        overlay.inspect(shown, session.getLocalizationManager().getCurrentLanguage(),
                session.getLocalizationManager().getDefaultLanguage(), fontManager);
        screenManager.showScreen(overlay);
    }

    private void handleGlobalShortcuts(InputManager input) {
        boolean shift = input.isShiftDown();
        boolean ctrl = input.isCtrlDown();

        if (devConsole != null && (justPressed(input, GLFW.GLFW_KEY_F1)
                || justPressed(input, GLFW.GLFW_KEY_GRAVE_ACCENT))) {
            screenManager.toggleScreen(QuakeStyleDevConsole.SCREEN_NAME);
            input.drainTypedChars();
        }
        // Wer tippt, löst keine Kurzbefehle aus; Escape schließt.
        if (journal.isVisible() || devConsole != null && devConsole.isVisible()) {
            if (justPressed(input, GLFW.GLFW_KEY_ESCAPE)) {
                screenManager.hideScreen(screenManager.getTopModalScreen().getName());
            }
            return;
        }
        if (justPressed(input, GLFW.GLFW_KEY_F6) && !shift) {
            PreferencesState prefs = session.getPreferencesState();
            prefs.setStreamerMode(!prefs.isStreamerMode());
        }
        if (justPressed(input, GLFW.GLFW_KEY_F10) && !shift) {
            screenManager.toggleScreen(TelemetryCornerHud.SCREEN_NAME);
        }

        int selfVoicingKey = keybindingRemapper.getKeyCode("SelfVoicing").orElse(GLFW.GLFW_KEY_V);
        if (justPressed(input, selfVoicingKey) && !ctrl && !shift && !screenManager.isModalActive()) {
            PreferencesState prefs = session.getPreferencesState();
            prefs.setSelfVoicing(!prefs.isSelfVoicing());
            ttsService.setEnabled(prefs.isSelfVoicing());
            toastOverlay.pushToast("Accessibility", "Self-Voicing: " + (prefs.isSelfVoicing() ? "ON" : "OFF"));
        }

        if (shift && justPressed(input, GLFW.GLFW_KEY_R) && api.getConfig().isStudioMode()) {
            onReload();
            return;
        }

        boolean wasdActive = session.getSceneController().getMotionController().hasActiveWasd()
                || stageControls.capturesKeys(session.getRuntime());

        if (!wasdActive && justPressed(input, GLFW.GLFW_KEY_D) && !shift && !ctrl && api.getConfig().isStudioMode()
                && liveDirectorScreen != null && !screenManager.isModalActive()) {
            liveDirectorScreen.setVisible(!liveDirectorScreen.isVisible());
            if (liveDirectorScreen.isVisible()) {
                liveDirectorScreen.onShow();
            }
        }

        // #2747: Übersetzungs-Ansicht, nur im Studio.
        if (shift && justPressed(input, GLFW.GLFW_KEY_F4) && api.getConfig().isStudioMode()
                && screenManager.getScreen("loc_review") != null && !screenManager.isModalActive()) {
            screenManager.showScreen("loc_review");
            return;
        }
        // #2752: Pseudo-Lokalisierung der Vorschau, nur im Studio.
        if (shift && justPressed(input, GLFW.GLFW_KEY_F9) && api.getConfig().isStudioMode()) {
            PseudoLocPreview.cycle();
            toastOverlay.pushToast("Studio", "Pseudo-Loc: " + PseudoLocPreview.mode());
        }
        // #2786, #2775: Skript-Editor, nur im Studio.
        if (shift && justPressed(input, GLFW.GLFW_KEY_F6) && api.getConfig().isStudioMode()
                && screenManager.getScreen("vjava_editor") != null && !screenManager.isModalActive()) {
            screenManager.showScreen("vjava_editor");
            return;
        }

        if (shift && justPressed(input, GLFW.GLFW_KEY_B) && bubbleScreen != null) {
            bubbleScreen.toggleEditorMode();
        }

        if (developerInspectorsScreen != null && api.getConfig().isStudioMode()) {
            int mods = shift ? GLFW.GLFW_MOD_SHIFT : 0;
            if (shift && justPressed(input, GLFW.GLFW_KEY_I)) {
                developerInspectorsScreen.triggerKeyBindings(GLFW.GLFW_KEY_I, mods);
            }
            if (shift && justPressed(input, GLFW.GLFW_KEY_C)) {
                developerInspectorsScreen.triggerKeyBindings(GLFW.GLFW_KEY_C, mods);
            }
            if (shift && justPressed(input, GLFW.GLFW_KEY_O)) {
                developerInspectorsScreen.triggerKeyBindings(GLFW.GLFW_KEY_O, mods);
            }
        }

        boolean safeAreaChord = input.isKeyDown(GLFW.GLFW_KEY_LEFT_SHIFT)
                || input.isKeyDown(GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (safeAreaChord && justPressed(input, GLFW.GLFW_KEY_F7)) {
            screenManager.toggleScreen(SafeAreaMaskScreen.SCREEN_NAME);
        }
        if (justPressed(input, GLFW.GLFW_KEY_F9) && !shift) {
            collisionDebugOverlayEnabled = !collisionDebugOverlayEnabled;
            api.setProperty("collisionDebugOverlay", collisionDebugOverlayEnabled);
            syncCollisionDebugOverlay();
        }

        // F3 (nur Entwicklungsmodus): UI-Overdraw-Heatmap (#1887).
        if (api.getConfig().isStudioMode() && justPressed(input, GLFW.GLFW_KEY_F3)) {
            uiOverdrawHeatmapEnabled = !uiOverdrawHeatmapEnabled;
            api.setProperty("uiOverdrawHeatmap", uiOverdrawHeatmapEnabled);
        }

        handleStage3dDebug(input);
        // Shift+F8: Übersetzungs-Prüfung in der Live-Vorschau (#2698).
        if (api.getConfig().isStudioMode() && shift && justPressed(input, GLFW.GLFW_KEY_F8)) {
            toggleLqaInspector();
            return;
        }
        // Shift+F7: Quell- und Zielsprache nebeneinander (#2801).
        if (api.getConfig().isStudioMode() && shift && justPressed(input, GLFW.GLFW_KEY_F7)) {
            toggleLocaleCurtain();
            return;
        }
        if (devConsole != null && comfort.developerShortcuts(shift, key -> justPressed(input, key))) {
            return;
        }
        if (extras.shortcuts(keybindingRemapper, key -> justPressed(input, key))) {
            return;
        }

        if (screenManager.isModalActive()) {
            if (justPressed(input, GLFW.GLFW_KEY_ESCAPE)) {
                Screen topModal = screenManager.getTopModalScreen();
                if (topModal instanceof ControlsScreen cs && cs.isCapturingKey()) {
                    return;
                }
                if (topModal != null && !MainMenuScreen.SCREEN_NAME.equals(topModal.getName())) {
                    screenManager.hideScreen(topModal.getName());
                    // Die Statistik legt sich am Skriptende von selbst vor das Spiel: Escape bzw. „Menü“ führt durch.
                    if (topModal instanceof ChoiceStatsScreen
                            && session.getRuntime().getStatus() == ScriptRuntime.Status.ENDED) {
                        screenManager.showScreen(mainMenuScreen);
                    }
                }
            }
            return;
        }

        if (justPressed(input, GLFW.GLFW_KEY_F8)) {
            screenManager.showScreen(photoHud);
            return;
        }
        // Belegt der Spieler J mit einer anderen Aktion, gilt seine Belegung (#0596).
        // Erst die Belegung prüfen: justPressed verbraucht den Tastendruck.
        if (keybindingRemapper.findActionForKey(GLFW.GLFW_KEY_J).isEmpty() && justPressed(input, GLFW.GLFW_KEY_J)
                && !ctrl && !shift && !isMainMenuCurrentlyVisible()) {
            // Das J selbst soll nicht im Block landen.
            input.drainTypedChars();
            screenManager.showScreen(journal);
            return;
        }

        int rollbackKey = keybindingRemapper.getKeyCode("Rollback").orElse(GLFW.GLFW_KEY_PAGE_UP);
        int rollForwardKey = keybindingRemapper.getKeyCode("RollForward").orElse(GLFW.GLFW_KEY_PAGE_DOWN);
        int quickSaveKey = keybindingRemapper.getKeyCode("QuickSave").orElse(GLFW.GLFW_KEY_S);
        int quickLoadKey = keybindingRemapper.getKeyCode("QuickLoad").orElse(GLFW.GLFW_KEY_L);
        int historyKey = keybindingRemapper.getKeyCode("History").orElse(GLFW.GLFW_KEY_H);
        int autoKey = keybindingRemapper.getKeyCode("Auto").orElse(GLFW.GLFW_KEY_A);
        int advanceKey = keybindingRemapper.getKeyCode("Advance").orElse(GLFW.GLFW_KEY_SPACE);
        int rightKey = keybindingRemapper.getKeyCode("Right").orElse(GLFW.GLFW_KEY_D);
        int skipKey = keybindingRemapper.getKeyCode("Skip").orElse(GLFW.GLFW_KEY_LEFT_CONTROL);

        // In-game shortcuts when no modal screen blocks input
        if (justPressed(input, rollbackKey)) {
            if (!session.rollback() && session.getStateStore().isRollbackBlocked() && toastOverlay != null) {
                toastOverlay.pushToast("Rollback Blocked", "Cannot roll back past a decision barrier.");
            }
        } else if (justPressed(input, rollForwardKey)) {
            session.rollForward();
        } else if (justPressed(input, quickSaveKey) && (!wasdActive || quickSaveKey != GLFW.GLFW_KEY_S)
                && !ctrl && !shift) {
            try {
                session.quickSave();
                toastOverlay.pushToast("Quick Save", "Saved to Quick Slot");
            } catch (IOException ex) {
                api.logError("QuickSave failed: " + ex.getMessage());
            }
        } else if (justPressed(input, quickLoadKey) && (!wasdActive || quickLoadKey != rightKey)
                && !ctrl && !shift) {
            try {
                if (session.getSaveManager().slotExists("quick")) {
                    session.quickLoad();
                    toastOverlay.pushToast("Quick Load", "Loaded Quick Slot");
                }
            } catch (IOException ex) {
                api.logError("QuickLoad failed: " + ex.getMessage());
            }
        } else if (justPressed(input, historyKey) && !ctrl && !shift) {
            historyLogScreen.refreshEntries();
            screenManager.showScreen(historyLogScreen);
        } else if (!ctrl && !shift && justPressed(input, GLFW.GLFW_KEY_B)) {
            ScriptRuntime runtime = session.getRuntime();
            ScriptRuntime.DialoguePrompt prompt = runtime.getActiveDialogue();
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE && prompt != null) {
                quoteBook.addQuote(prompt.speakerName(), prompt.interpolatedText(), runtime.getCurrentLabel());
                if (toastOverlay != null) {
                    toastOverlay.pushToast("Quote Book", "Zitat gespeichert");
                }
            }
        } else if (justPressed(input, autoKey) && (!wasdActive || autoKey != GLFW.GLFW_KEY_A)
                && !ctrl && !shift) {
            advScreen.toggleAuto();
            toastOverlay.setAutoPillActive(advScreen.isAutoActive());
        } else if (justPressed(input, GLFW.GLFW_KEY_ESCAPE)) {
            screenManager.showScreen(mainMenuScreen);
        } else if (switchScanner == null && (justPressed(input, advanceKey)
                || (advanceKey == GLFW.GLFW_KEY_SPACE && justPressed(input, GLFW.GLFW_KEY_ENTER)))
                && !ctrl && !shift) {
            advanceCurrentDialogueMode();
            // Die Weiter-Taste löst nicht zusätzlich das fokussierte Widget aus (#2427).
            screenManager.suppressWidgetKeyPress(advanceKey);
            if (advanceKey == GLFW.GLFW_KEY_SPACE) {
                screenManager.suppressWidgetKeyPress(GLFW.GLFW_KEY_ENTER);
            }
        }

        boolean skipHeld = input.isKeyDown(skipKey) || (skipKey == GLFW.GLFW_KEY_LEFT_CONTROL && ctrl);
        if (skipHeld && advScreen != null) {
            advScreen.setSkipActive(true);
            toastOverlay.setSkipPillActive(true);
        }
    }

    // F4 (nur Entwicklungsmodus): Kollisionskaesten, Koordinaten, Flugkamera; C kopiert die Lage als vJava.
    private void handleStage3dDebug(InputManager input) {
        if (!api.getConfig().isStudioMode() || screenManager.isModalActive()) {
            return;
        }
        var sim = session.getRuntime().getStage3dSimulation();
        if (justPressed(input, GLFW.GLFW_KEY_F4) && session.getRuntime().getStage3d().active()) {
            sim.setDebug(!sim.debug());
        }
        if (sim.debug() && justPressed(input, GLFW.GLFW_KEY_C) && !input.isShiftDown()) {
            String line = sim.vjavaLine();
            api.logInfo(line);
            if (glEnabled) {
                GLFW.glfwSetClipboardString(0L, line);
            }
            if (toastOverlay != null) {
                toastOverlay.pushToast("3D", "Kopiert: " + line);
            }
        }
    }

    // Spielbedienung nur mit dem Gamepad: A weiter, Y Verlauf, X Auto (auf der 3D-Buehne wie A),
    // RB/LB Schnellspeichern/-laden, View Speichern, Start Menü. In Menüs übernimmt ScreenManager (Steuerkreuz, A, B).
    private void handleGamepadShortcuts(InputManager input) {
        boolean free = !screenManager.isModalActive()
                && !(screenManager.getFocusedNode() instanceof OnScreenVirtualKeyboard)
                && !stageControls.menuMode();
        boolean chord = comfort.chords(input, free);
        if (screenManager.isModalActive() || screenManager.getFocusedNode() instanceof OnScreenVirtualKeyboard) {
            return;
        }
        if (chord && free) {
            screenManager.suppressGamepadConfirm();
            return;
        }
        // Menuemodus der 3D-Welt: A/X waehlen (ScreenManager), sonst wirkt nur Start.
        if (stageControls.menuMode()) {
            if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_START)) {
                screenManager.showScreen(mainMenuScreen);
            }
            return;
        }
        boolean stage = session.getRuntime().getStage3d().active();
        boolean advance = input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A)
                || stage && input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_X);
        advance &= !gameDraw.consumedActions().contains("confirm");
        try {
            if (advance && (stageControls.walking() || !screenManager.hasActiveFocus())) {
                advanceCurrentDialogueMode();
                screenManager.suppressGamepadConfirm();
            } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_Y)) {
                historyLogScreen.refreshEntries();
                screenManager.showScreen(historyLogScreen);
            } else if (!stage && input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_X)) {
                advScreen.toggleAuto();
                toastOverlay.setAutoPillActive(advScreen.isAutoActive());
            } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER)) {
                session.quickSave();
                toastOverlay.pushToast("Quick Save", "Saved to Quick Slot");
            } else if (comfort.leftBumperTapped() && session.getSaveManager().slotExists("quick")) {
                session.quickLoad();
                toastOverlay.pushToast("Quick Load", "Loaded Quick Slot");
            } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_BACK)) {
                saveLoadScreen.setMode(SaveLoadScreen.Mode.SAVE);
                screenManager.showScreen(saveLoadScreen);
            } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_START)) {
                screenManager.showScreen(mainMenuScreen);
            }
        } catch (IOException ex) {
            api.logError("Gamepad quick save/load failed: " + ex.getMessage());
        }
    }

    private void syncGamepadHint(InputManager input) {
        boolean pad = glyphResolver.activeDevice().isGamepad();
        if (pad && glEnabled && input != null && input.getActiveGamepadId() >= 0) {
            glyphResolver.setGamepadName(GLFW.glfwGetGamepadName(input.getActiveGamepadId()));
        }
        gamepadHintScreen.setVisible(pad);
        if (pad) {
            gamepadHintScreen.showHint(screenManager.isModalActive(), stageControls.walking(),
                    stageControls.menuMode(), session.getRuntime().getStage3d().active());
        }
    }

    private void syncCollisionDebugOverlay() {
        if (app == null || app.getSceneGraph() == null) {
            return;
        }
        SceneGraph graph = app.getSceneGraph();
        graph.removeByTag(SceneGraph.LAYER_INSPECTOR, COLLISION_DEBUG_TAG);
        if (!collisionDebugOverlayEnabled || session == null) {
            return;
        }
        SceneNode banner = new SceneNode("collision_debug:banner", COLLISION_DEBUG_TAG);
        banner.getTransform().setXpos(16.0f).setYpos(16.0f);
        banner.setSize(220.0f, 28.0f);
        banner.setFillColorRgba(new float[]{0.05f, 0.14f, 0.10f, 0.78f});
        banner.setBorderThickness(2.0f);
        banner.setBorderColorRgba(new float[]{0.15f, 0.95f, 0.55f, 0.95f});
        graph.addNode(SceneGraph.LAYER_INSPECTOR, banner);

        SceneController sc = session.getSceneController();
        ObjectMotionController motion = sc.getMotionController();
        for (java.util.Map.Entry<String, SpriteNode> entry : sc.getActiveSprites().entrySet()) {
            Rect2f box = motion.resolveDebugHitbox(entry.getKey(), entry.getValue());
            SceneNode boxNode = new SceneNode("collision_debug:sprite:" + entry.getKey(), COLLISION_DEBUG_TAG);
            boxNode.getTransform().setXpos(box.x()).setYpos(box.y());
            boxNode.setSize(Math.max(1.0f, box.width()), Math.max(1.0f, box.height()));
            boxNode.setFillColorRgba(new float[]{0.10f, 0.90f, 0.45f, 0.16f});
            boxNode.setBorderThickness(2.0f);
            boxNode.setBorderColorRgba(new float[]{0.15f, 1.0f, 0.50f, 0.92f});
            graph.addNode(SceneGraph.LAYER_INSPECTOR, boxNode);
        }
        for (java.util.Map.Entry<String, Rect2f> zone : motion.getTriggerZoneRects().entrySet()) {
            Rect2f zr = zone.getValue();
            SceneNode zoneNode = new SceneNode("collision_debug:zone:" + zone.getKey(), COLLISION_DEBUG_TAG);
            zoneNode.getTransform().setXpos(zr.x()).setYpos(zr.y());
            zoneNode.setSize(Math.max(1.0f, zr.width()), Math.max(1.0f, zr.height()));
            zoneNode.setFillColorRgba(new float[]{1.0f, 0.85f, 0.15f, 0.14f});
            zoneNode.setBorderThickness(2.0f);
            zoneNode.setBorderColorRgba(new float[]{1.0f, 0.85f, 0.15f, 0.92f});
            graph.addNode(SceneGraph.LAYER_INSPECTOR, zoneNode);
        }
    }

    private void advanceCurrentDialogueMode() {
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        if (status == ScriptRuntime.Status.WAITING_DIALOGUE || status == ScriptRuntime.Status.PAUSING) {
            String mode = resolveDialogueMode();
            switch (mode) {
                case "NVL" -> nvlScreen.handlePrimaryAdvance();
                case "BUBBLE" -> bubbleScreen.handlePrimaryAdvance();
                default -> advScreen.handlePrimaryAdvance();
            }
        }
    }

    /** Der Screen aus {@code config: overlay_screen} steht, solange gespielt wird, auch nach dem Laden. */
    private void syncProjectOverlay() {
        Object name = session.getRuntime().getProjectAst().configValues().get("overlay_screen");
        Screen overlay = name != null ? screenManager.getScreen(name.toString()) : null;
        if (overlay == null) {
            return;
        }
        boolean playing = !isMainMenuCurrentlyVisible()
                && session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED;
        if (playing && !overlay.isVisible()) {
            screenManager.showScreen(overlay);
        } else if (!playing && overlay.isVisible()) {
            screenManager.hideScreenImmediate(overlay.getName());
        }
    }

    private void syncDialogueAndOverlayScreens() {
        syncProjectOverlay();
        if (mainMenuScreen.isVisible()) {
            advScreen.setVisible(false);
            nvlScreen.setVisible(false);
            bubbleScreen.setVisible(false);
            quickMenuScreen.setVisible(false);
            actionPill.setVisible(false);
            choiceMenuScreen.setVisible(false);
            inputOverlayScreen.setVisible(false);
            return;
        }

        ScriptRuntime.Status status = session.getRuntime().getStatus();
        String mode = resolveDialogueMode();
        boolean showDialogue = status == ScriptRuntime.Status.WAITING_DIALOGUE
                || status == ScriptRuntime.Status.WAITING_MENU
                || status == ScriptRuntime.Status.PAUSING;

        if ("NVL".equals(mode) || (session.getRuntime().isNvlMode() && !"BUBBLE".equals(mode))) {
            advScreen.setVisible(false);
            bubbleScreen.setVisible(false);
            nvlScreen.setVisible(showDialogue);
            if (showDialogue) {
                nvlScreen.syncFromRuntime(false);
            }
        } else if ("BUBBLE".equals(mode)) {
            advScreen.setVisible(false);
            nvlScreen.setVisible(false);
            bubbleScreen.setVisible(showDialogue);
            if (showDialogue) {
                bubbleScreen.syncFromRuntime(false);
            }
        } else {
            nvlScreen.setVisible(false);
            bubbleScreen.setVisible(false);
            advScreen.setVisible(showDialogue);
            if (showDialogue) {
                advScreen.syncFromRuntime(false);
            }
        }

        boolean quickMenu = showDialogue
                && session.getStateStore().getBoolean(QuickMenuScreen.VISIBLE_VARIABLE, true);
        String actionBar = session.getPreferencesState().getActionBar();
        boolean pill = quickMenu && !ActionPillScreen.OFF.equals(actionBar);
        if (pill) {
            actionPill.apply(actionBar);
        }
        actionPill.setVisible(pill);
        quickMenuScreen.setVisible(quickMenu && !pill);
        if (status == ScriptRuntime.Status.WAITING_MENU) {
            choiceMenuScreen.setVisible(true);
            choiceMenuScreen.syncFromRuntime(false);
        } else {
            choiceMenuScreen.setVisible(false);
        }

        if (status == ScriptRuntime.Status.WAITING_INPUT) {
            inputOverlayScreen.setVisible(true);
            inputOverlayScreen.syncFromRuntime(false);
        } else {
            inputOverlayScreen.setVisible(false);
        }

        ScriptRuntime.DialoguePrompt dlg = session.getRuntime().getActiveDialogue();
        if (dlg != null && !Objects.equals(dlg.lineId(), lastSpokenLineId)) {
            lastSpokenLineId = dlg.lineId();
            if (ttsService.isEnabled()) {
                ttsService.speak(dlg.interpolatedText());
            }
        }
    }

    private String resolveDialogueMode() {
        String mode = session.getPreferencesState().getDialogueMode();
        if (mode == null || mode.isBlank()) {
            return "ADV";
        }
        return mode.trim().toUpperCase(Locale.ROOT);
    }

    private void syncActionPromptOverlay() {
        if (actionPromptOverlay == null || session == null) {
            return;
        }
        if (screenManager.isModalActive()) {
            actionPromptOverlay.updatePrompt(false, 0.0f, 0.0f, "", "");
            return;
        }
        SceneController sc = session.getSceneController();
        ObjectMotionController motion = sc.getMotionController();
        String playerTag = motion.getPrimaryWasdTag();
        if (playerTag == null) {
            actionPromptOverlay.updatePrompt(false, 0.0f, 0.0f, "", "");
            return;
        }
        SpriteNode playerSprite = sc.getActiveSprite(playerTag);
        if (playerSprite == null) {
            actionPromptOverlay.updatePrompt(false, 0.0f, 0.0f, "", "");
            return;
        }
        float px = playerSprite.getTransform().getXpos();
        float py = playerSprite.getTransform().getYpos();
        SpriteNode nearestPartner = null;
        double nearestDist = Double.MAX_VALUE;
        for (String partnerTag : motion.getInteractivePartnersFor(playerTag)) {
            SpriteNode partner = sc.getActiveSprite(partnerTag);
            if (partner == null) {
                continue;
            }
            double dist = Math.hypot(partner.getTransform().getXpos() - px, partner.getTransform().getYpos() - py);
            if (dist <= ACTION_PROMPT_MAX_DISTANCE && dist < nearestDist) {
                nearestDist = dist;
                nearestPartner = partner;
            }
        }
        if (nearestPartner == null) {
            actionPromptOverlay.updatePrompt(false, 0.0f, 0.0f, "", "");
            return;
        }
        int interactKey = keybindingRemapper.getKeyCode("Interact").orElse(GLFW.GLFW_KEY_E);
        String keyBadge = ControlsScreen.formatKeyName(interactKey);
        actionPromptOverlay.updatePrompt(
                true,
                nearestPartner.getTransform().getXpos(),
                nearestPartner.getTransform().getYpos(),
                keyBadge,
                "Untersuchen"
        );
    }

    private static KeybindingRemapper createDefaultKeybindingRemapper() {
        KeybindingRemapper remapper = new KeybindingRemapper();
        remapper.registerDefault("Advance", GLFW.GLFW_KEY_SPACE);
        remapper.registerDefault("QuickSave", GLFW.GLFW_KEY_S);
        remapper.registerDefault("QuickLoad", GLFW.GLFW_KEY_L);
        remapper.registerDefault("Auto", GLFW.GLFW_KEY_A);
        remapper.registerDefault("Skip", GLFW.GLFW_KEY_LEFT_CONTROL);
        remapper.registerDefault("History", GLFW.GLFW_KEY_H);
        remapper.registerDefault("Rollback", GLFW.GLFW_KEY_PAGE_UP);
        remapper.registerDefault("RollForward", GLFW.GLFW_KEY_PAGE_DOWN);
        remapper.registerDefault("SelfVoicing", GLFW.GLFW_KEY_V);
        remapper.registerDefault("Up", GLFW.GLFW_KEY_W);
        remapper.registerDefault("Down", GLFW.GLFW_KEY_DOWN);
        remapper.registerDefault("Left", GLFW.GLFW_KEY_LEFT);
        remapper.registerDefault("Right", GLFW.GLFW_KEY_D);
        remapper.registerDefault("Jump", GLFW.GLFW_KEY_UP);
        remapper.registerDefault("Interact", GLFW.GLFW_KEY_E);
        remapper.registerDefault("Camera", GLFW.GLFW_KEY_T);
        remapper.registerDefault("CheatSheet", GLFW.GLFW_KEY_F2);
        remapper.registerDefault("QuickMixer", GLFW.GLFW_KEY_F5);
        remapper.registerDefault("BugReport", GLFW.GLFW_KEY_F12);
        return remapper;
    }

    private void applyPreferencesToSubsystems(PreferencesState prefs) {
        fontManager.setGlobalTextScale(prefs.getUiTextScale());
        fontManager.setBionicReading(prefs.isBionicReading());
        if (prefs.isHighContrastDyslexiaFont()) {
            DyslexiaTypographyProfile.DEFAULT.activate(fontManager, screenManager);
        } else {
            DyslexiaTypographyProfile.deactivate(fontManager, screenManager);
        }
        ttsService.setEnabled(prefs.isSelfVoicing());
        InputTimingAccessibilityPanel.apply(prefs);
        api.getInput().setGamepadDeadzone(prefs.getGamepadDeadzone());
        api.getInput().setStickOuterThreshold(prefs.getStickOuterThreshold());
        screenManager.getGamepadRouter().setDeadzone(prefs.getGamepadDeadzone());
        colorBlindnessFilter.setMode(prefs.isHighContrastDyslexiaFont()
                ? ColorBlindnessFilter.AccessibilityMode.HIGH_CONTRAST
                : ColorBlindnessFilter.AccessibilityMode.NONE);
        colorVision.apply(prefs);
        if (app.getActivePipeline() instanceof RenderPipeline2D pipeline2D) {
            pipeline2D.setColorBlindnessFilter(colorVision.filter());
        }
        if ("3D".equalsIgnoreCase(prefs.getRenderMode())) {
            app.switchRenderPipeline(RenderMode.MODE_3D);
        }
    }

    private boolean justPressed(InputManager input, int key) {
        if (key < 0 || key >= prevKeys.length) {
            return false;
        }
        boolean down = input.isKeyDown(key);
        boolean result = down && !prevKeys[key];
        prevKeys[key] = down;
        return result && !gameDraw.consumedKeys().contains(key);
    }

    @Override
    public void onOrientationChanged(ScreenOrientation orientation, int width, int height) {
        screenManager.setLogicalSize(width, height);
        advScreen.applyOrientation(orientation,
                PortraitLayout.of(api.getConfig().logicalWidth(), api.getConfig().logicalHeight()));
        // Das alte Bild hat noch das alte Format.
        transitionManager.cancel();
    }

    private boolean simulationPaused;
    private SwitchScanningNavigator switchScanner;
    private double switchScanSeconds;

    /**
     * Hält die Spielsimulation an; die Oberfläche bleibt bedienbar ({@code #1354}).
     *
     * @param paused {@code true} zum Anhalten
     */
    public void setSimulationPaused(boolean paused) {
        this.simulationPaused = paused;
    }

    /**
     * Liefert, ob die Simulation angehalten ist.
     *
     * @return {@code true} bei Pause
     */
    public boolean isSimulationPaused() {
        return simulationPaused;
    }

    @Override
    public void setStudioMinimized(boolean minimized) {
        if (!initialized) {
            return;
        }
        if (minimized) {
            screenManager.showScreen(new MiniInspectorScreen(this::isSimulationPaused, this::setSimulationPaused,
                    () -> session.getStateStore().snapshotMap(), this::onReload));
        } else {
            screenManager.hideScreenImmediate(MiniInspectorScreen.SCREEN_NAME);
            setSimulationPaused(false);
        }
    }

    @Override
    public void renderUi(double elapsedSeconds) {
        if (!initialized || !glEnabled) {
            return;
        }
        try {
            renderFrame(elapsedSeconds);
        } catch (RuntimeException | Error ex) {
            noteCrash(ex);
            throw ex;
        }
    }

    private void renderFrame(double elapsedSeconds) {
        IRenderPipeline active = app.getActivePipeline();
        if (active instanceof RenderPipeline2D pipeline2D) {
            applyStylePatches();
            Rect2f letterbox = pipeline2D.getLastLetterboxViewport();
            if (letterbox.width() > 0.0f) {
                setFrameSize(pipeline2D.getWindowWidth(), pipeline2D.getWindowHeight());
            }
            // Überspringen wechselt hart, sonst bliebe das Bild beim ersten Stand des Übergangs stehen.
            if (transitionManager.isActive() && advScreen != null
                    && (advScreen.isSkipActive() || advScreen.isSkipToChoiceActive())) {
                transitionManager.cancel();
            }
            transitionManager.renderStage(pipeline2D.getOffscreenFramebuffer(), textureManager);
            if (uiOverdrawHeatmapEnabled) {
                pipeline2D.beginUiOverdraw(uiOverdrawHeatmap);
            }
            capturePhoto(pipeline2D);
            screenManager.render(pipeline2D, fontManager, textureManager, elapsedSeconds);
            pipeline2D.endUiOverdraw();
            if (pipette != null && pipette.pending()) {
                Framebuffer frame = pipeline2D.getOffscreenFramebuffer();
                pipette.sample(frame.readPixelsRgba(), frame.getWidth(), frame.getHeight(),
                        api.getConfig().logicalWidth());
            }
            limitFlashes(pipeline2D, elapsedSeconds);
            extras.afterUi(pipeline2D);
            if (api.getConfig().isStudioMode()) {
                extras.studioPreview(pipeline2D, colorVision.filter());
            }
        }
    }

    // Schnappschuss des Foto-Modus (#1963): vor der Oberfläche, damit sie nicht im Bild ist.
    private void capturePhoto(RenderPipeline2D pipeline) {
        try {
            Path file = photoHud.captureIfRequested(pipeline, fontManager, textureManager,
                    session.getSaveManager().getSavesDir().resolve("photos"));
            if (file != null) {
                toastOverlay.pushToast("Foto-Modus", "Gespeichert: " + file.getFileName());
            }
        } catch (IOException ex) {
            api.logError("Foto konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    // Blitzschutz (#1882): letzter Schritt über Bühne und Oberfläche.
    private void limitFlashes(RenderPipeline2D pipeline, double elapsedSeconds) {
        if (session.getPreferencesState().isFlashProtection()) {
            Framebuffer frame = pipeline.getOffscreenFramebuffer();
            flashLimiter.apply(frame.getWidth(), frame.getHeight(), Math.max(0.0, elapsedSeconds - lastRenderSeconds));
        } else {
            flashLimiter.dispose();
        }
        lastRenderSeconds = elapsedSeconds;
    }

    @Override
    public void onReload() {
        Path projectRoot = api.getConfig().projectDir().toAbsolutePath().normalize();
        if (!Files.isDirectory(projectRoot)) {
            return;
        }
        ScriptRuntime.ExecutionSnapshot snapshot = session.getRuntime().snapshotExecution();
        java.util.Map<String, Object> vars = session.getStateStore().snapshotMap();
        try {
            // Innerhalb des try: ein Tippfehler meldet Datei:Zeile, die alte Sitzung laeuft weiter.
            VJavaAst.ProjectAst rescanned = ProjectScanner.scan(projectRoot);
            // Vor der neuen Sitzung: sie meldet ihre Dienste schon im Konstruktor an.
            de.swfdtf.parser.GameCode gameCode = session.getRuntime().compileGameCodeFor(rescanned);
            ScriptSession reloaded = new ScriptSession(
                    rescanned,
                    api,
                    app.getSceneGraph(),
                    textureManager,
                    glEnabled,
                    projectRoot.resolve("saves")
            );
            if (gameCode != null) {
                reloaded.getRuntime().setGameCode(gameCode);
            }
            reloaded.getRuntime().compile();
            reloaded.getStateStore().restoreMap(vars);
            reloaded.getRuntime().setAudioBridge(audioEngine.createScriptAudioBridge());
            reloaded.getRuntime().setGameErrorListener(this::showGameError);
            reloaded.getSceneController().setTransitionListener((context, expr) -> handleSceneTransition(expr));
            reloaded.getRuntime().restoreExecution(snapshot);
            reloaded.getRuntime().reapplyRooms3d(session.getRuntime());
            this.session = reloaded;
            rebuildScreens();
            api.logInfo("Live Reload completed cleanly for project: " + projectRoot.getFileName());
            if (toastOverlay != null) {
                toastOverlay.pushToast("Live Reload", "Reloaded .vjava scripts cleanly");
            }
        } catch (Exception ex) {
            api.logError("Live Reload failed: " + ex.getMessage(), ex);
            if (toastOverlay != null) {
                toastOverlay.pushToast("Reload Error", ex.getMessage());
            }
        }
    }

    // Die Screens halten die Sitzung, mit der sie gebaut wurden: nach dem Neuladen neu bauen, offene wieder zeigen.
    private void rebuildScreens() {
        java.util.List<String> open = screenManager.getVisibleScreensSorted().stream().map(Screen::getName).toList();
        screenManager.resetFocusForReload();
        buildAndRegisterScreens(false);
        if (api.getConfig().isStudioMode()) {
            attachStudioToolsIfPresent();
        }
        open.forEach(screenManager::showScreen);
    }

    @Override
    public void dispose() {
        if (hotPatch != null) {
            try {
                hotPatch.close();
            } catch (IOException ex) {
                api.logWarn("Live-Style-Brücke: " + ex.getMessage());
            }
            hotPatch = null;
        }
        if (codexScreen != null && codexScreen.isVisible()) {
            codexScreen.saveViewState();
        }
        try {
            if (session != null) {
                session.saveMetaState();
            }
        } catch (IOException ex) {
            if (api != null) {
                api.logWarn("Failed to save meta state on shutdown: " + ex.getMessage());
            }
        }
        if (ttsService != null) {
            ttsService.dispose();
        }
        if (audioEngine != null) {
            audioEngine.dispose();
        }
        if (stageBackdrop != null) {
            if (app.getActivePipeline() instanceof RenderPipeline2D pipeline2D) {
                pipeline2D.setBackdrop(null);
            }
            stageBackdrop.dispose();
        }
        if (extras != null) {
            extras.dispose();
        }
        if (recovery != null) {
            recovery.close();
        }
        if (crashSaves != null && !crashed) {
            try {
                CrashRecoveryPromptScreen.markStopped(crashSaves);
            } catch (IOException ex) {
                api.logWarn("Laufmarke bleibt liegen: " + ex.getMessage());
            }
        }
        uiOverdrawHeatmap.close();
        flashLimiter.dispose();
        if (transitionManager != null) {
            transitionManager.disposeGl();
        }
        if (fontManager != null) {
            fontManager.dispose();
        }
        if (textureManager != null) {
            textureManager.dispose();
        }
    }

    /**
     * Ob gerade mit Figur und Kamera in der 3D-Welt gespielt wird (Bildschirmknoepfe fuer Finger zeigen).
     *
     * @return {@code true} beim Laufen ohne Menue
     */
    public boolean stageWalking() {
        return stageControls.walking() && stageControls.capturesKeys(session.getRuntime())
                && session.getRuntime().getStage3dSimulation().exploring()
                && !screenManager.isModalActive() && !mainMenuScreen.isVisible();
    }

    /**
     * Ob ein neu aufgesetzter Finger an dieser Stelle die Buehne steuert statt die Oberflaeche zu bedienen. Die
     * Plattform entscheidet das beim Aufsetzen und behaelt es bis zum Abheben.
     *
     * @param x logische Koordinate, in schwarzen Balken auch ausserhalb
     * @param y logische Koordinate
     * @return {@code true}: weiter mit {@link #stageTouch}, sonst als Maus melden
     */
    public boolean stageTakesTouch(float x, float y) {
        return stageWalking() && !screenManager.takesPointer(x, y)
                && !advScreen.panelContains(advScreen.localX(x), advScreen.localY(y));
    }

    /**
     * Ein Finger auf der Buehne, mehrere gleichzeitig (links Stick, rechts Wischen). Wirkt im naechsten Bild.
     *
     * @param id    Finger, ab 1
     * @param phase Art
     * @param x     logische Koordinate
     * @param y     logische Koordinate
     */
    public void stageTouch(long id, Stage3DInput.Phase phase, float x, float y) {
        stageControls.touch(new Stage3DInput.Pointer(id, phase, x, y));
    }

    /** Bricht alle Finger auf der Buehne ab, ohne dass das als Antippen zaehlt. */
    public void releaseStageTouches() {
        stageControls.releaseTouches(session.getRuntime());
    }

    /** Interagieren ueber einen Bildschirmknopf, wirkt wie {@code E}. */
    public void stageInteract() {
        stageControls.requestInteract();
    }

    /**
     * Regelt Aufloesung und Schatten der Buehne nach der Bildzeit; ohne Buehnenanzeige ohne Wirkung.
     *
     * @param quality Regler oder {@code null}
     */
    public void setStageQuality(de.swfdtf.graphics.stage3d.render.Stage3DQuality quality) {
        if (stageBackdrop != null) {
            stageBackdrop.setQuality(quality);
        }
    }

    /**
     * Returns the session value.
     *
     * @return the resulting value
     */
    public ScriptSession getSession() {
        return session;
    }

    /**
     * Liefert das UI-Audio-Theme; Überschreiben wirkt sofort ({@code #1946}).
     *
     * @return Audio-Theme
     */
    public UiAudioThemeSheet getUiAudioTheme() {
        return uiAudioTheme;
    }

    /**
     * Liefert das Theme-Token-Sheet der {@code .vjava}-Screens ({@code #1842}).
     *
     * @return Token-Sheet
     */
    public UiThemeTokenSheet getThemeSheet() {
        return themeSheet;
    }

    /**
     * Returns the screenManager value.
     *
     * @return the resulting value
     */
    public ScreenManager getScreenManager() {
        return screenManager;
    }

    /**
     * Returns the audioEngine value.
     *
     * @return the resulting value
     */
    public AudioEngine getAudioEngine() {
        return audioEngine;
    }

    /**
     * Returns the fontManager value.
     *
     * @return the resulting value
     */
    public FontManager getFontManager() {
        return fontManager;
    }

    /**
     * Returns the textureManager value.
     *
     * @return the resulting value
     */
    public TextureManager getTextureManager() {
        return textureManager;
    }

    /**
     * Returns the animationEngine value.
     *
     * @return the resulting value
     */
    public AnimationEngine getAnimationEngine() {
        return animationEngine;
    }

    /**
     * Returns the transitionManager value.
     *
     * @return the resulting value
     */
    public TransitionManager getTransitionManager() {
        return transitionManager;
    }

    /**
     * Returns the lipSyncAnalyzer value.
     *
     * @return the resulting value
     */
    public LipSyncAnalyzer getLipSyncAnalyzer() {
        return lipSyncAnalyzer;
    }

    /**
     * Returns the ttsService value.
     *
     * @return the resulting value
     */
    public TextToSpeechService getTtsService() {
        return ttsService;
    }

    /**
     * Returns the mainMenuScreen value.
     *
     * @return the resulting value
     */
    public MainMenuScreen getMainMenuScreen() {
        return mainMenuScreen;
    }

    /**
     * Returns the advScreen value.
     *
     * @return the resulting value
     */
    public AdvDialogueScreen getAdvScreen() {
        return advScreen;
    }

    /**
     * Returns the nvlScreen value.
     *
     * @return the resulting value
     */
    public NvlDialogueScreen getNvlScreen() {
        return nvlScreen;
    }

    /**
     * Returns the bubbleScreen value.
     *
     * @return the resulting value
     */
    public BubbleDialogueScreen getBubbleScreen() {
        return bubbleScreen;
    }

    /**
     * Returns the choiceMenuScreen value.
     *
     * @return the resulting value
     */
    public ChoiceMenuScreen getChoiceMenuScreen() {
        return choiceMenuScreen;
    }

    /**
     * Returns the preferencesScreen value.
     *
     * @return the resulting value
     */
    public PreferencesScreen getPreferencesScreen() {
        return preferencesScreen;
    }

    /**
     * Returns the toastOverlay value.
     *
     * @return the resulting value
     */
    public NotificationToastOverlay getToastOverlay() {
        return toastOverlay;
    }

    /**
     * Returns the wired auto-save scheduler instance.
     *
     * @return active {@link AutoSaveScheduler}, or {@code null} before {@link #init}
     */
    public AutoSaveScheduler getAutoSaveScheduler() {
        return autoSaveScheduler;
    }
}
