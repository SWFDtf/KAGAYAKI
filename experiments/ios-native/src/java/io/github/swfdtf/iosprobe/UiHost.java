package io.github.swfdtf.iosprobe;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import de.swfdtf.graphics.stage3d.render.Stage3DBackdrop;
import de.swfdtf.graphics.stage3d.render.Stage3DQuality;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.Stage3DMeshLoader;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.AutoSaveScheduler;
import de.swfdtf.state.ChapterRegistry;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.QuoteBook;
import de.swfdtf.state.RelationshipAffinityTracker;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.ui.AboutScreen;
import de.swfdtf.ui.AchievementsScreen;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.BubbleDialogueScreen;
import de.swfdtf.ui.ChapterSelectScreen;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.CodexScreen;
import de.swfdtf.ui.ConfirmationDialogScreen;
import de.swfdtf.ui.ControlsScreen;
import de.swfdtf.ui.EndingsTreeScreen;
import de.swfdtf.ui.GalleryScreen;
import de.swfdtf.ui.HistoryLogScreen;
import de.swfdtf.ui.InputOverlayScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.MusicRoomScreen;
import de.swfdtf.ui.NotificationToastOverlay;
import de.swfdtf.ui.NvlDialogueScreen;
import de.swfdtf.ui.PreferencesScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.QuoteBookScreen;
import de.swfdtf.ui.RelationshipOverviewScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenAstBuilder;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.UiExport;
import de.swfdtf.ui.UiStage;
import de.swfdtf.ui.UiThemeTokenSheet;

import io.github.swfdtf.androidprobe.ScriptDriver;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Sitzung und Desktop-Screens fuer den iOS-Host. Verdrahtung und Reihenfolge wie in
 * {@code GameRuntimeCoordinator}, das selbst an OpenGL, OpenAL und GLFW haengt.
 */
final class UiHost {

    private static final String RESUME_SLOT = "resume";

    private final EngineAPI api;
    private final VJavaAst.ProjectAst ast;
    final ScriptSession session;
    final ScreenManager screens = new ScreenManager();
    final int width;
    final int height;

    private AdvDialogueScreen adv;
    private NvlDialogueScreen nvl;
    private BubbleDialogueScreen bubble;
    private QuickMenuScreen quickMenu;
    private ChoiceMenuScreen choice;
    private InputOverlayScreen input;
    private MainMenuScreen mainMenu;
    private MobileLayout mobileMenu;
    SaveLoadScreen saveLoad;
    private HistoryLogScreen history;
    private NotificationToastOverlay toast;
    private AutoSaveScheduler autoSave;
    private ScriptRuntime.Status lastStatus;
    private List<TextInput> inputs = List.of();
    private UiThemeTokenSheet theme;
    private boolean downHandled;
    private float appliedScale;
    private int nvlScroll;
    final List<String> screenNames = new ArrayList<>();
    private final KeybindingRemapper keys = new KeybindingRemapper();
    private final Stage3DQuality quality = new Stage3DQuality();
    private final Stage3DBackdrop backdrop;
    private UiStage stage;

    UiHost(Path project, JavaBlockCompiler.CompiledBytecodePackage blocks, ScriptRuntime.AudioBridge audio)
            throws IOException {
        ast = ProjectScanner.scan(project);
        api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        if (ast.descriptor() != null) {
            api.setProjectDescriptor(ast.descriptor());
        }
        ProjectDescriptor descriptor = ast.descriptor();
        // Die App ist fest im Querformat: eine hochkante Buehne wird durch 1920x1080 ersetzt.
        boolean landscape = descriptor != null && descriptor.getLogicalWidth() >= descriptor.getLogicalHeight();
        width = landscape ? descriptor.getLogicalWidth() : 1920;
        height = landscape ? descriptor.getLogicalHeight() : 1080;
        api.registerService(Stage3DMeshes.class, new Stage3DMeshLoader(api));
        session = new ScriptSession(ast, api);
        backdrop = new Stage3DBackdrop(() -> session.getRuntime().getStage3d(), IosGl3::new,
                new IosStage3DAssets(project), api::logWarn);
        backdrop.setQuality(quality);
        api.getInput().setLogicalSize(width, height);
        session.getRuntime().setPrecompiledBlocks(JavaBlockCompiler.loadFromBytecode(blocks));
        session.getRuntime().setAudioBridge(audio);
        ScriptDriver.installOwnClasses(session.getRuntime());
        buildScreens();
    }

    private void buildScreens() {
        screens.setLogicalSize(width, height);
        screens.setLayoutLanguage(session.getLocalizationManager().getCurrentLanguage());
        session.getLocalizationManager().addLanguageChangeListener(screens::setLayoutLanguage);
        autoSave = new AutoSaveScheduler(session.getSaveManager(),
                () -> session.createSaveSlotData("auto_pending", "Auto Save", 0, 0, null));
        CodexGlossaryManager codex = new CodexGlossaryManager(session.getPersistentState());
        ChapterRegistry chapters = new ChapterRegistry(session.getPersistentState());
        RelationshipAffinityTracker relationships = new RelationshipAffinityTracker(session.getStateStore());
        QuoteBook quotes = new QuoteBook(session.getPersistentState());
        api.registerService(ScreenManager.class, screens);
        api.registerService(AutoSaveScheduler.class, autoSave);
        api.registerService(CodexGlossaryManager.class, codex);
        api.registerService(ChapterRegistry.class, chapters);
        api.registerService(RelationshipAffinityTracker.class, relationships);
        api.registerService(QuoteBook.class, quotes);

        adv = hidden(new AdvDialogueScreen(session, screens));
        nvl = hidden(new NvlDialogueScreen(session));
        bubble = hidden(new BubbleDialogueScreen(session));
        quickMenu = hidden(new QuickMenuScreen(session, screens));
        MobileLayout.enlarge(quickMenu, this::showMainMenu);
        choice = hidden(new ChoiceMenuScreen(session));
        choice.bindStatHintPreference(session.getPreferencesState());
        input = hidden(new InputOverlayScreen(session));
        mainMenu = hidden(new MainMenuScreen(session, screens));
        mobileMenu = new MobileLayout(mainMenu, width, height, () -> {
            hideMainMenus();
            syncScreens();
        });
        saveLoad = hidden(new SaveLoadScreen(session, screens));
        history = hidden(new HistoryLogScreen(session, screens));
        hidden(new PreferencesScreen(session, screens));
        hidden(new ControlsScreen(screens, keys));
        api.setProperty(EngineAPI.RENDER_BACKEND_PROPERTY, "UIKit (iOS)");
        hidden(new AboutScreen(session, screens));
        hidden(new GalleryScreen(session, screens));
        hidden(new MusicRoomScreen(session, screens));
        hidden(new EndingsTreeScreen(session, screens));
        hidden(new AchievementsScreen(session, screens));
        hidden(new ConfirmationDialogScreen(screens));
        hidden(new CodexScreen(codex, screens));
        hidden(new ChapterSelectScreen(chapters, session, screens));
        hidden(new RelationshipOverviewScreen(relationships, screens));
        hidden(new QuoteBookScreen(quotes, screens));
        toast = new NotificationToastOverlay(session, screens);
        screens.showScreen(toast);
        stage = new UiStage(session, screens, adv, api.getInput(), keys, width, height);
        mobileMenu.addStageControls(screens, stage, quickMenu, session, this::showMainMenu);

        theme = new UiThemeTokenSheet();
        theme.load(ast.configValues());
        for (VJavaAst.ScreenDef def : ast.screens().values()) {
            Screen custom = hidden(ScreenAstBuilder.build(def, session.getRuntime(), this::action, theme));
            if ("persistent_hud".equals(def.name())) {
                screens.showScreen(custom);
            }
        }
    }

    private <T extends Screen> T hidden(T screen) {
        screen.setVisible(false);
        screens.registerScreen(screen);
        screenNames.add(screen.getName());
        return screen;
    }

    // Wie GameRuntimeCoordinator#showPrimaryMainMenu.
    void showMainMenu() {
        String name = MainMenuScreen.SCREEN_NAME;
        ProjectDescriptor descriptor = api.getProjectDescriptor();
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        boolean running = status != ScriptRuntime.Status.READY && status != ScriptRuntime.Status.ENDED;
        mobileMenu.running(running);
        // Waehrend eines Spiels immer das eingebaute Menue: nur dort gibt es den Rueckweg.
        if (!running && descriptor != null && descriptor.isUseCustomMainMenuScreen()) {
            for (String custom : List.of(descriptor.getCustomMainMenuScreenName(), "template_main_menu",
                    "main_menu")) {
                if (screens.getScreen(custom) != null) {
                    name = custom;
                    break;
                }
            }
        }
        screens.showScreen(name);
    }

    private void hideMainMenus() {
        screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        screens.hideScreenImmediate("template_main_menu");
        screens.hideScreenImmediate("main_menu");
        if (api.getProjectDescriptor() != null) {
            screens.hideScreenImmediate(api.getProjectDescriptor().getCustomMainMenuScreenName());
        }
    }

    // Wie GameRuntimeCoordinator#handleAstScreenAction.
    private void action(String action) {
        String trimmed = action == null ? "" : action.trim();
        int first = trimmed.indexOf('"');
        int last = trimmed.lastIndexOf('"');
        String argument = first >= 0 && last > first ? trimmed.substring(first + 1, last).trim() : null;
        if (trimmed.startsWith("jump:")) {
            session.getRuntime().jumpToLabel(trimmed.substring(5).trim());
        } else if (trimmed.startsWith("show_screen:")) {
            open(trimmed.substring(12).trim());
        } else if (trimmed.startsWith("hide_screen:")) {
            screens.hideScreen(trimmed.substring(12).trim());
        } else if ("start".equalsIgnoreCase(trimmed) || "Start()".equalsIgnoreCase(trimmed)) {
            hideMainMenus();
            session.start();
        } else if ("quit".equalsIgnoreCase(trimmed) || "Quit()".equalsIgnoreCase(trimmed)) {
            api.requestQuit();
        } else if ("QuickSave()".equalsIgnoreCase(trimmed) || "QuickLoad()".equalsIgnoreCase(trimmed)) {
            quick("QuickSave()".equalsIgnoreCase(trimmed));
        } else if (trimmed.startsWith("Jump(") && argument != null) {
            hideMainMenus();
            session.getRuntime().jumpToLabel(argument);
        } else if (trimmed.startsWith("ShowMenu(") && argument != null) {
            open(alias(argument));
        } else if (trimmed.startsWith("SetTheme(") && argument != null) {
            theme.activate(argument);
        } else if (trimmed.startsWith("Hide(") && argument != null) {
            screens.hideScreen(alias(argument));
        } else if ("Return()".equalsIgnoreCase(trimmed)) {
            Screen top = screens.getTopModalScreen();
            if (top != null && !MainMenuScreen.SCREEN_NAME.equals(top.getName())) {
                screens.hideScreen(top.getName());
            }
        }
    }

    // Jeder Weg ins Hauptmenue laeuft ueber showMainMenu: nur so gibt es "Weiterspielen".
    private void open(String screen) {
        ProjectDescriptor descriptor = api.getProjectDescriptor();
        if (MainMenuScreen.SCREEN_NAME.equals(screen) || "main_menu".equals(screen)
                || "template_main_menu".equals(screen)
                || descriptor != null && screen.equals(descriptor.getCustomMainMenuScreenName())) {
            showMainMenu();
        } else {
            screens.showScreen(screen);
        }
    }

    private static String alias(String screen) {
        return switch (screen) {
            case "save_screen", "load_screen" -> SaveLoadScreen.SCREEN_NAME;
            case "preferences_screen" -> PreferencesScreen.SCREEN_NAME;
            default -> screen;
        };
    }

    private void quick(boolean save) {
        try {
            if (save) {
                session.quickSave();
                toast.pushToast("Quick Save", "Saved to Quick Slot");
            } else if (session.getSaveManager().slotExists("quick")) {
                session.quickLoad();
                toast.pushToast("Quick Load", "Loaded Quick Slot");
            }
        } catch (IOException e) {
            api.logError("Quick save/load failed: " + e.getMessage());
        }
    }

    void tick(double dt) {
        stage.apply(menuOpen(), mainMenu.isVisible());
        // Hinter dem Hauptmenue steht das Spiel: sonst liefen Pausen und Auswahl-Fristen weiter.
        if (!mainMenu.isVisible()) {
            session.update(dt);
        }
        SceneController scene = session.getSceneController();
        scene.updateMotion(dt, ObjectMotionController.MotionInput.NONE);
        for (SpriteNode sprite : scene.getActiveSprites().values()) {
            sprite.update(dt);
        }
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        if (autoSave.isEnabled()) {
            try {
                if (status == ScriptRuntime.Status.WAITING_MENU && lastStatus != status) {
                    autoSave.forceSave();
                } else {
                    autoSave.update(dt);
                }
            } catch (UncheckedIOException e) {
                api.logWarn("Auto-save skipped due to I/O error: " + e.getMessage());
            }
        }
        lastStatus = status;
        syncScreens();
        stage.draw(playing());
        screens.update(dt, null);
        stage.read(dt, menuOpen());
    }

    private boolean playing() {
        return !mainMenu.isVisible() && session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED;
    }

    private boolean menuOpen() {
        return screens.isModalActive() || mainMenu.isVisible();
    }

    private String dialogueMode() {
        String mode = session.getPreferencesState().getDialogueMode();
        return mode == null || mode.isBlank() ? "ADV" : mode.trim().toUpperCase(Locale.ROOT);
    }

    // Wie GameRuntimeCoordinator#syncDialogueAndOverlayScreens.
    // Knoepfe und Textbox wachsen mit dem Regler "UI Text Scale"; die Schrift skaliert UiExport.
    private void applyTextScale() {
        float scale = session.getPreferencesState().getUiTextScale();
        if (scale != appliedScale) {
            appliedScale = scale;
            MobileLayout.scale(mobileMenu, quickMenu, adv, scale);
        }
        MobileLayout.scaleChoices(choice, scale);
    }

    private void syncScreens() {
        applyTextScale();
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        boolean menu = mainMenu.isVisible();
        if (menu) {
            mobileMenu.running(status != ScriptRuntime.Status.READY && status != ScriptRuntime.Status.ENDED);
        }
        boolean dialogue = !menu && (status == ScriptRuntime.Status.WAITING_DIALOGUE
                || status == ScriptRuntime.Status.WAITING_MENU || status == ScriptRuntime.Status.PAUSING);
        String mode = dialogueMode();
        boolean showNvl = "NVL".equals(mode) || session.getRuntime().isNvlMode() && !"BUBBLE".equals(mode);
        boolean showBubble = !showNvl && "BUBBLE".equals(mode);
        nvl.setVisible(dialogue && showNvl);
        bubble.setVisible(dialogue && showBubble);
        adv.setVisible(dialogue && !showNvl && !showBubble);
        if (nvl.isVisible()) {
            nvl.syncFromRuntime(false);
            if (MobileLayout.wrapNvl(nvl, appliedScale)) {
                nvlScroll = 2;
            }
            if (nvlScroll > 0) {
                // Erst nach dem naechsten Layout kennt der Ausschnitt sein neues Ende.
                nvlScroll--;
                nvl.getViewport().setScrollY(Float.MAX_VALUE);
            }
        } else if (bubble.isVisible()) {
            bubble.syncFromRuntime(false);
        } else if (adv.isVisible()) {
            adv.syncFromRuntime(false);
        }
        // vJava-Schalter wie am Desktop: untere Leiste standardmaessig an, die im Dialogkasten aus.
        adv.getQuickMenuRow().setVisible(session.getStateStore().getBoolean("textbox_quick_menu", false));
        if (!menu) {
            mobileMenu.reset();
        }
        quickMenu.setVisible(dialogue && session.getStateStore().getBoolean("quick_menu", true));
        choice.setVisible(!menu && status == ScriptRuntime.Status.WAITING_MENU);
        if (choice.isVisible()) {
            choice.syncFromRuntime(false);
        }
        input.setVisible(!menu && status == ScriptRuntime.Status.WAITING_INPUT);
        if (input.isVisible()) {
            input.syncFromRuntime(false);
        }
        stage.syncOverlay(menu);
        mobileMenu.updateStageControls(!menu, session.getStateStore().getBoolean("quick_menu", true));
        stage.bindGlyphs();
    }

    /** Beruehrung in logischen Koordinaten; {@code phase} 0 = ab, 1 = bewegt, 2 = auf, 3 = abgebrochen. */
    void pointer(int phase, float x, float y) {
        if (phase == 0) {
            downHandled = stage.press(x, y, playing());
        } else if (phase == 2) {
            // Ein Tipp, den weder Druecken noch Loslassen nimmt, schaltet wie ein Klick auf die Buehne weiter.
            // Der Dialogkasten schaltet selbst schon beim Druecken.
            boolean handled = screens.dispatchMouseUp(x, y, 0);
            if (!handled && !downHandled && !screens.isModalActive() && !mainMenu.isVisible()) {
                advance();
            }
        } else if (phase == 3) {
            screens.dispatchMouseUp(-1, -1, 0);
        } else if (screens.getTopModalScreen() != null && screens.getTopModalScreen().getRoot() != null) {
            screens.getTopModalScreen().getRoot().dispatchMouseMove(x, y);
        }
        syncScreens();
    }

    private void advance() {
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        if (status == ScriptRuntime.Status.WAITING_DIALOGUE || status == ScriptRuntime.Status.PAUSING) {
            if (nvl.isVisible()) {
                nvl.handlePrimaryAdvance();
            } else if (bubble.isVisible()) {
                bubble.handlePrimaryAdvance();
            } else {
                adv.handlePrimaryAdvance();
            }
        }
    }

    void scroll(float x, float y, double amount) {
        screens.dispatchMouseScroll(x, y, amount);
    }

    /** Wie die Escape-Taste am Desktop: oberstes Fenster schliessen, sonst ins Hauptmenue. */
    void escape() {
        if (screens.isModalActive()) {
            Screen top = screens.getTopModalScreen();
            if (top != null && !MainMenuScreen.SCREEN_NAME.equals(top.getName())) {
                screens.hideScreen(top.getName());
            }
        } else {
            showMainMenu();
        }
        syncScreens();
    }

    /** Text aus der Bildschirmtastatur in das Feld {@code index} der letzten Zeichenliste. */
    void text(int index, String value) {
        if (index >= 0 && index < inputs.size()) {
            TextInput field = inputs.get(index);
            if (field == input.getTextInput()) {
                input.submitCurrentText(field.setText(value).getText());
                syncScreens();
            } else {
                field.setText(value);
            }
        }
    }

    String ui() {
        UiExport.Frame frame = UiExport.export(screens, session.getPreferencesState().getUiTextScale());
        inputs = frame.inputs();
        return frame.list();
    }

    boolean quitRequested() {
        return api.isQuitRequested();
    }

    /** {@return Gesamt-, Musik-, Klang-, Sprach- und Umgebungslautstaerke als Tonbefehl} */
    String mix() {
        PreferencesState prefs = session.getPreferencesState();
        return "mix\t" + prefs.getMasterVolume() + '\t' + prefs.getMusicVolume() + '\t' + prefs.getSoundVolume()
                + '\t' + prefs.getVoiceVolume() + '\t' + prefs.getAmbientVolume();
    }

    void saveMetaState() {
        try {
            session.saveMetaState();
        } catch (IOException e) {
            api.logWarn("Meta state not saved: " + e.getMessage());
        }
    }

    /** Autoplay-Schritt wie in der JVM-Referenz ({@code ScriptDriver#step}), ohne Hauptmenue. */
    void step() {
        ScriptRuntime runtime = session.getRuntime();
        if (mainMenu.isVisible()) {
            hideMainMenus();
            session.start();
            syncScreens();
            return;
        }
        switch (runtime.getStatus()) {
            case WAITING_MENU -> session.choose(runtime.getActiveMenu().options().stream()
                    .filter(o -> o.visible() && o.enabled()).findFirst().orElseThrow().index());
            case WAITING_INPUT -> session.submitInput(runtime.getActiveInput().defaultValue());
            case PAUSING -> session.update(60.0);
            default -> session.advance();
        }
        syncScreens();
    }

    boolean started() {
        return !mainMenu.isVisible();
    }

    /** {@return ob das Hauptmenue das oberste Fenster ist} */
    boolean atMainMenu() {
        return mainMenu.isVisible() && screens.getTopModalScreen() == mainMenu;
    }

    /** {@return die aktuelle Zeile im Format der JVM-Referenz} */
    String line() {
        ScriptRuntime runtime = session.getRuntime();
        return switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt d = runtime.getActiveDialogue();
                yield (d.speakerName() == null ? "" : d.speakerName() + ": ") + d.interpolatedText();
            }
            case WAITING_MENU -> "[Menue] " + runtime.getActiveMenu().options().stream()
                    .filter(o -> o.visible() && o.enabled()).map(ScriptRuntime.ChoiceOption::text)
                    .collect(Collectors.toList());
            case WAITING_INPUT -> "[Eingabe] " + runtime.getActiveInput().prompt();
            default -> "[" + runtime.getStatus() + "]";
        };
    }

    /** {@return alle Zustandsvariablen als JSON, sortiert} */
    String state() {
        return session.getStateStore().keys().stream().sorted()
                .map(key -> key + "=" + SaveValueCodec.encode(session.getStateStore().get(key)))
                .collect(Collectors.joining("\n"));
    }

    /** Zeichnet die Buehne in den aktuellen Ausschnitt; ohne aktive Buehne passiert nichts. */
    boolean drawStage() {
        if (!backdrop.active()) {
            return false;
        }
        backdrop.draw();
        return true;
    }

    boolean stageTakesTouch(float x, float y) {
        return !mainMenu.isVisible() && stage.takesTouch(x, y);
    }

    void stageTouch(long id, int phase, float x, float y) {
        stage.touch(id, Stage3DInput.Phase.values()[phase], x, y);
    }

    void releaseStageTouches() {
        stage.release();
    }

    /** {@return ob die eigenen Knoepfe der 3D-Welt samt Menue-Knopf stehen} */
    boolean stageMenuKey() {
        return mobileMenu.stageMenuKey();
    }

    /** {@return Fuss und Knauf des Sticks ({@code x, y, x, y}), sonst leer} */
    float[] stick() {
        return stage.walking() ? session.getRuntime().getStage3dSimulation().stick() : new float[0];
    }

    /** {@return Messstufe, Figur und Kamera fuer das Protokoll; leer ohne Buehne} */
    String stageInfo() {
        Stage3D world = session.getRuntime().getStage3d();
        if (!world.active()) {
            return "";
        }
        Stage3D.Instance player = world.instance("player");
        return String.format(Locale.ROOT, "scale=%.2f shadow=%d player=%s yaw=%.1f pitch=%.1f camera=%s status=%s",
                quality.scale(), quality.shadowSize(), player == null ? "-" : player.position(), world.cameraYaw(),
                world.cameraPitch(), world.cameraPosition(), session.getRuntime().getStatus());
    }

    /** Sichert beim Wechsel in den Hintergrund; liefert, ob es etwas fortzusetzen gibt. */
    boolean background() {
        saveMetaState();
        ScriptRuntime.Status status = session.getRuntime().getStatus();
        if (status == ScriptRuntime.Status.READY || status == ScriptRuntime.Status.ENDED) {
            return false;
        }
        try {
            session.saveToSlot(RESUME_SLOT, "Fortsetzen", 0, 0, null);
            return true;
        } catch (IOException e) {
            api.logWarn("Stand nicht gesichert: " + e.getMessage());
            return false;
        }
    }

    /** Nach Prozessende durch das System weiter, wo das Spiel war. */
    void resume() throws IOException {
        if (session.getSaveManager().slotExists(RESUME_SLOT)) {
            hideMainMenus();
            session.loadFromSlot(RESUME_SLOT);
            syncScreens();
        }
    }

    void openForMetadata(String screen) {
        history.refreshEntries();
        screens.showScreen(screen);
        screens.update(0.1, null);
        ui();
        screens.hideScreenImmediate(screen);
    }
}
