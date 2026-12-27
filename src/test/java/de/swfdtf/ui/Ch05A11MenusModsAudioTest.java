package de.swfdtf.ui;

import de.swfdtf.audio.AudioChannel;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputActionSet;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.core.PowerState;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.tools.StudioWindowController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 5, Teil A11: Menüs, Mods und Audio ({@code #1976}–{@code #1988}). */
class Ch05A11MenusModsAudioTest {

    private static final double FRAME = 1.0 / 60;

    @TempDir
    Path tempDir;

    private EngineApplication app;
    private ScreenManager screens;

    @AfterEach
    void close() {
        System.clearProperty("kagayaki.crashRecovery");
        if (app != null) {
            app.close();
        }
    }

    private static Path project(Path dir, String extra) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("main.vjava"), extra + """

                define l = Character("Lena")

                label start:
                    $ flag = 7
                    l "Eins."
                    l "Zwei."
                    return
                """);
        return dir;
    }

    private EngineApplication build(Path dir, EngineMode mode) {
        app = new EngineApplication(EngineConfig.builder().projectDir(dir).engineMode(mode).headless(true).build(),
                null, new GameRuntimeCoordinator(true));
        return app;
    }

    private void start() {
        app.initialize();
        screens = app.getApi().requireService(ScreenManager.class);
        frames(2);
    }

    private void game() throws IOException {
        build(project(tempDir.resolve("game"), ""), EngineMode.STANDALONE_GAME);
        start();
    }

    private void play() {
        screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        session().start("start");
        frames(30);
    }

    private ScriptSession session() {
        return app.getApi().requireService(ScriptSession.class);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            app.stepOnce(FRAME);
        }
    }

    private InputManager input() {
        return app.getApi().getInput();
    }

    private void press(int key) {
        input().onKey(key, 0, GLFW.GLFW_PRESS, 0);
        frames(1);
        input().onKey(key, 0, GLFW.GLFW_RELEASE, 0);
        frames(1);
    }

    private boolean visible(String screen) {
        Screen found = screens.getScreen(screen);
        return found != null && found.isVisible();
    }

    private static UiNode find(UiNode node, String id) {
        if (id.equals(node.getId())) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = find(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private UiNode node(String screen, String id) {
        return find(screens.getScreen(screen).getRoot(), id);
    }

    private void click(UiNode target) {
        float x = target.getBounds().x() + target.getBounds().width() / 2;
        float y = target.getBounds().y() + target.getBounds().height() / 2;
        screens.dispatchMouseDown(x, y, 0);
        screens.dispatchMouseUp(x, y, 0);
    }

    // ---------------------------------------------------------------- #1976

    @Test
    void voiceTokensPressExactlyTheAuthorisedButtonsAndLeaveTypingAlone() throws IOException {
        ScreenManager stack = new ScreenManager();
        List<String> pressed = new ArrayList<>();
        Fixed root = new Fixed();
        TextButton save = new TextButton("Speichern", () -> pressed.add("save"));
        save.setId("save");
        TextButton delete = new TextButton("Löschen", () -> pressed.add("delete"));
        delete.setId("delete");
        TextInput name = new TextInput("", null);
        root.addChildAt(save, 0, 0, 100, 40);
        root.addChildAt(delete, 0, 50, 100, 40);
        root.addChildAt(name, 0, 100, 100, 40);
        Screen menu = new Screen("menu", 10, false);
        menu.setRoot(root);
        stack.showScreen(menu);
        VoiceCommandUiRouter router = new VoiceCommandUiRouter(stack).bind("Speichern", "menu", "save");

        assertTrue(router.route(" speichern "));
        assertFalse(router.route("Löschen"), "nicht freigegeben");
        assertEquals(List.of("save"), pressed);
        stack.requestFocus(name);
        assertFalse(router.route("speichern"), "während der Eingabe");
        assertEquals("", name.getText());
        stack.requestFocus(save);
        save.setEnabled(false);
        assertFalse(router.route("speichern"), "gesperrter Knopf");
        assertEquals(List.of("save"), pressed);

        game();
        play();
        VoiceCommandUiRouter wired = app.getApi().requireService(VoiceCommandUiRouter.class);
        assertTrue(wired.route("Speichern"));
        frames(2);
        assertTrue(visible(SaveLoadScreen.SCREEN_NAME));
        assertFalse(wired.route("Weiter"), "hinter einem modalen Screen");
    }

    // ---------------------------------------------------------------- #1977

    @Test
    void reboundKeysAndButtonsAppearAtOnceInTheRightDiagram() throws IOException {
        game();
        play();
        press(GLFW.GLFW_KEY_F2);
        assertTrue(visible(ControlsCheatSheetOverlay.SCREEN_NAME));
        String sheet = ControlsCheatSheetOverlay.SCREEN_NAME;
        assertTrue(text(sheet, "kb-" + GLFW.GLFW_KEY_H).contains("History"));

        app.getApi().requireService(KeybindingRemapper.class).rebind("History", GLFW.GLFW_KEY_K);
        frames(1);
        assertTrue(text(sheet, "kb-" + GLFW.GLFW_KEY_K).contains("History"));
        assertFalse(text(sheet, "kb-" + GLFW.GLFW_KEY_H).contains("History"));
        String bumper = "pad-" + GLFW.GLFW_GAMEPAD_BUTTON_Y;
        assertTrue(text(sheet, bumper).contains("History"), "Controller bleibt unberührt");

        screens.getActionGlyphResolver().actionStack().pushSet(InputActionSet.builder("remap").priority(10)
                .bind("History", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_X)).build());
        frames(1);
        assertTrue(text(sheet, "pad-" + GLFW.GLFW_GAMEPAD_BUTTON_X).contains("History"));
        assertFalse(text(sheet, bumper).contains("History"));
        press(GLFW.GLFW_KEY_F2);
        assertFalse(visible(sheet));
    }

    private String text(String screen, String id) {
        return ((TextButton) node(screen, id)).getText();
    }

    // ---------------------------------------------------------------- #1978

    @Test
    void lowBatteryWarnsOncePolitely() throws IOException {
        game();
        NotificationToastOverlay toasts = (NotificationToastOverlay) screens
                .getScreen(NotificationToastOverlay.SCREEN_NAME);
        List<String> announced = new ArrayList<>();
        AriaLiveRegionManager live = new AriaLiveRegionManager(
                (said, politeness) -> announced.add(politeness + ": " + said));
        toasts.setLiveRegions(live);
        AtomicReference<PowerState.Snapshot> state = new AtomicReference<>(PowerState.Snapshot.battery(16));
        HandheldPowerBadgeWidget badge = new HandheldPowerBadgeWidget(state::get, Runnable::run, toasts::pushToast);
        badge.update(1);
        assertEquals("16 %", badge.badgeText());
        live.update(5);
        assertTrue(announced.isEmpty());
        for (int percent : new int[] {14, 13, 12}) {
            state.set(PowerState.Snapshot.battery(percent));
            badge.update(31);
        }
        state.set(new PowerState.Snapshot(PowerState.PowerSource.AC, false, 40, true));
        badge.update(31);
        assertTrue(badge.chargingShown());
        state.set(PowerState.Snapshot.battery(9));
        badge.update(31);
        live.update(5);
        live.update(5);
        assertEquals(1, announced.size(), announced.toString());
        assertTrue(announced.get(0).startsWith("POLITE: Akku schwach"), announced.get(0));
        assertTrue(announced.get(0).contains("speichern"));
        app.close();

        build(project(tempDir.resolve("deck"), ""), EngineMode.STANDALONE_GAME);
        app.getApi().registerService(PowerState.Probe.class, () -> PowerState.Snapshot.battery(50));
        start();
        assertTrue(visible(HandheldPowerBadgeWidget.SCREEN_NAME));
        assertEquals("50 %", ((HandheldPowerBadgeWidget) screens.getScreen(HandheldPowerBadgeWidget.SCREEN_NAME))
                .badgeText());
    }

    // ---------------------------------------------------------------- #1979

    @Test
    void clickRippleNeverTakesTheClick() throws IOException {
        game();
        session().getPreferencesState().setClickRipples(true);
        frames(1);
        assertTrue(visible(CursorClickRippleEffect.SCREEN_NAME));
        TextButton start = ((MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME)).getStartButton();
        float x = start.getBounds().x() + 20;
        float y = start.getBounds().y() + 20;
        input().onCursorPos(x, y);
        frames(1);
        input().onMouseButton(0, GLFW.GLFW_PRESS, 0);
        frames(1);
        CursorClickRippleEffect effect = (CursorClickRippleEffect) screens
                .getScreen(CursorClickRippleEffect.SCREEN_NAME);
        assertFalse(effect.ripples().isEmpty(), "Ring unter dem Zeiger");
        input().onMouseButton(0, GLFW.GLFW_RELEASE, 0);
        frames(2);
        assertFalse(visible(MainMenuScreen.SCREEN_NAME), "der Knopf darunter wurde gedrückt");
    }

    // ---------------------------------------------------------------- #1980 (Teilbeleg, Ziel bleibt offen)

    @Test
    void languageSwitchAppliesTheOpticalFactor() throws IOException {
        game();
        FontManager fonts = app.getApi().requireService(FontManager.class);
        float german = fonts.scaleFontSize(28);
        session().getLocalizationManager().setLanguage("japanese");
        assertEquals(german * 0.9f, fonts.scaleFontSize(28), 0.01f);
        session().getLocalizationManager().setLanguage("deutsch");
        assertEquals(german, fonts.scaleFontSize(28), 0.01f);
    }

    // ---------------------------------------------------------------- #1981

    @Test
    void previewModesNeverTouchStoredPreferences() throws IOException {
        Path dir = project(tempDir.resolve("studio"), "");
        build(dir, EngineMode.STUDIO_DUAL_WINDOW);
        start();
        StudioWindowController studio = app.getApi().requireService(StudioWindowController.class);
        PreferencesState prefs = session().getPreferencesState();
        prefs.save(dir.resolve("saves"));
        String stored = Files.readString(dir.resolve("saves/preferences.json"));
        AccessibilitySimulatorToolbar toolbar = (AccessibilitySimulatorToolbar) studio.uiStylePanel().node()
                .getParent().getChildren().stream().filter(AccessibilitySimulatorToolbar.class::isInstance)
                .findFirst().orElseThrow();
        for (AccessibilitySimulatorToolbar.Mode mode : AccessibilitySimulatorToolbar.Mode.values()) {
            ((TextButton) find(toolbar, "a11y-preview-" + mode.name())).click();
            frames(2);
            assertEquals(mode.name(), app.getApi().getProperty("studio.previewFilter"));
            prefs.save(dir.resolve("saves"));
            assertEquals(stored, Files.readString(dir.resolve("saves/preferences.json")), mode.name());
        }
    }

    // ---------------------------------------------------------------- #1982

    @Test
    void snippetClickInsertsValidScreenSyntaxAtTheCursor() {
        TextInput editor = new TextInput("", null).setMultiline(true);
        UiSnippetHistoryDrawer drawer = new UiSnippetHistoryDrawer(() -> editor);
        for (int i = 0; i < 30; i++) {
            drawer.observeClipboard("textbutton \"Nr " + i + "\" action Return()");
        }
        drawer.observeClipboard("irgendein Text");
        assertEquals(UiSnippetHistoryDrawer.HISTORY_LIMIT, drawer.history().size());
        assertTrue(drawer.history().get(0).contains("Nr 29"));

        int entries = UiSnippetHistoryDrawer.PATTERNS.size() + drawer.history().size();
        for (int i = 0; i < entries; i++) {
            editor.setText("screen s():\n    vbox:\n        text \"oben\"\n    text \"unten\"\n");
            editor.setCursorIndex(editor.getText().indexOf("oben\"") + 5);
            ((TextButton) find(drawer, "snippet-" + i)).click();
            String result = editor.getText();
            assertTrue(result.indexOf("oben") < editor.getCursorIndex()
                    && editor.getCursorIndex() <= result.indexOf("unten"), result);
            assertEquals(1, VJavaParser.parse(Path.of("s.vjava"), result).screens().size(), result);
        }
        editor.setText("screen s():\n    vbox:\n\n");
        editor.setCursorIndex(editor.getText().length() - 1);
        drawer.insert(UiSnippetHistoryDrawer.PATTERNS.get(0).get(1));
        assertTrue(editor.getText().contains("    vbox:\n        flexbox:\n            direction row"),
                editor.getText());
        VJavaParser.parse(Path.of("s.vjava"), editor.getText());
    }

    // ---------------------------------------------------------------- #1983

    @Test
    void minigamePausesTheDialogAndLeavesNoListenerBehind() throws IOException {
        game();
        play();
        MinigameOverlayContainer box = app.getApi().requireService(MinigameOverlayContainer.class);
        AdvDialogueScreen adv = (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
        session().getPreferencesState().setAutoForwardDelaySeconds(0.5f);
        adv.setAutoActive(true);
        List<String> heard = new ArrayList<>();
        for (boolean abort : new boolean[] {true, false}) {
            String line = session().getRuntime().getActiveDialogue().interpolatedText();
            box.start(sandbox -> {
                sandbox.onKey(key -> heard.add("key"));
                sandbox.onClick((x, y) -> heard.add("click"));
                sandbox.addCleanup(() -> heard.add("cleanup"));
            });
            frames(600);
            assertEquals(line, session().getRuntime().getActiveDialogue().interpolatedText(), "Dialog steht");
            press(GLFW.GLFW_KEY_SPACE);
            screens.dispatchMouseDown(960, 540, 0);
            assertEquals(line, session().getRuntime().getActiveDialogue().interpolatedText());
            assertEquals(List.of("key", "click"), heard);
            if (abort) {
                press(GLFW.GLFW_KEY_ESCAPE);
            } else {
                box.finish();
            }
            assertEquals(0, box.listenerCount());
            assertFalse(box.running());
            assertFalse(visible(MinigameOverlayContainer.SCREEN_NAME));
            assertEquals(List.of("key", "click", "cleanup"), heard);
            screens.dispatchKeyPressed(GLFW.GLFW_KEY_X, 0);
            assertEquals(3, heard.size(), "niemand hört mehr zu");
            heard.clear();
        }
        String line = session().getRuntime().getActiveDialogue().interpolatedText();
        frames(600);
        assertTrue(session().getRuntime().getActiveDialogue() == null
                || !line.equals(session().getRuntime().getActiveDialogue().interpolatedText()), "läuft weiter");
    }

    // ---------------------------------------------------------------- #1984

    private static void mod(Path mods, String id, String extra) throws IOException {
        Files.createDirectories(mods.resolve(id));
        Files.writeString(mods.resolve(id).resolve("mod.toml"),
                "id = \"" + id + "\"\nversion = \"1.0.0\"\n" + extra);
        Files.writeString(mods.resolve(id).resolve("shared.png"), id);
    }

    @Test
    void missingDependencyTurnsTheEntryRedAndDisablesApplyWithTooltip() throws IOException {
        Path dir = project(tempDir.resolve("modded"), "");
        mod(dir.resolve("mods"), "addon", "[dependencies]\nbase = \"*\"\n");
        mod(dir.resolve("mods"), "base", "");
        mod(dir.resolve("mods"), "extra", "");
        build(dir, EngineMode.STANDALONE_GAME);
        start();
        UiNode entry = screens.getScreen(MainMenuScreen.SCREEN_NAME).getRoot();
        click(findButton(entry, "Mods"));
        frames(2);
        ModLoadOrderScreen mods = (ModLoadOrderScreen) screens.getScreen(ModLoadOrderScreen.SCREEN_NAME);
        assertTrue(mods.isVisible());
        assertTrue(mods.applyButton().isEnabled());
        assertNotNull(find(mods.getRoot(), "mod-conflict-base"), "Dateikonflikt-Marke");

        click(find(mods.getRoot(), "mod-toggle-base"));
        frames(1);
        assertEquals(ThemePalette.ERROR, mods.row("addon").getBackgroundColorHex());
        assertEquals(ThemePalette.PANEL_SURFACE, mods.row("extra").getBackgroundColorHex());
        TextButton apply = mods.applyButton();
        assertFalse(apply.isEnabled());
        assertTrue(apply.getTooltipText().contains("base"), apply.getTooltipText());
        input().onCursorPos(apply.getBounds().x() + 20, apply.getBounds().y() + 20);
        frames(120);
        assertTrue(visible(ScreenManager.TOOLTIP_OVERLAY_NAME), "Tooltip auch am gesperrten Knopf");

        click(find(mods.getRoot(), "mod-toggle-base"));
        frames(1);
        // Ziehen: "extra" an die erste Stelle.
        UiNode row = mods.row("extra");
        float x = row.getBounds().x() + 600;
        screens.dispatchMouseDown(x, row.getBounds().y() + 20, 0);
        screens.dispatchMouseUp(x, mods.row(mods.order().get(0)).getBounds().y() + 20, 0);
        frames(1);
        assertEquals(List.of("extra", "addon", "base"), mods.order());
        click(mods.applyButton());
        ModLibrary library = new ModLibrary(dir.resolve("mods"));
        assertEquals(List.of("extra", "base", "addon"),
                library.loadOrder().stream().map(m -> m.manifest().id()).toList(), "Abhängigkeit bleibt davor");
    }

    private static UiNode findButton(UiNode node, String label) {
        if (node instanceof TextButton button && button.getText().equals(label)) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = findButton(child, label);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- #1985

    @Test
    void recoveryPromptOpensAfterACrashEvenWithABrokenSkin() throws IOException {
        Path dir = project(tempDir.resolve("broken"), """
                screen kaputt():
                    flexbox:
                        direction seitwaerts
                        text "x"
                """);
        Files.createDirectories(dir.resolve("assets/fonts"));
        Files.writeString(dir.resolve("assets/fonts/default.ttf"), "kein Font");
        mod(dir.resolve("mods"), "base", "");
        assertThrows(RuntimeException.class, () -> build(dir, EngineMode.STANDALONE_GAME).initialize(),
                "der Skin ist wirklich defekt");
        app.close();

        System.setProperty("kagayaki.crashRecovery", "true");
        Files.createDirectories(dir.resolve("saves"));
        Files.writeString(dir.resolve("saves/" + CrashRecoveryPromptScreen.MARKER), "java.lang.Error: Absturz");
        build(dir, EngineMode.STANDALONE_GAME);
        start();
        CrashRecoveryPromptScreen prompt = (CrashRecoveryPromptScreen) screens
                .getScreen(CrashRecoveryPromptScreen.SCREEN_NAME);
        assertTrue(prompt.isVisible());
        assertEquals(prompt, screens.getTopModalScreen());
        PreferencesState prefs = session().getPreferencesState();
        prefs.setUiScale(1.75f);
        click(node(CrashRecoveryPromptScreen.SCREEN_NAME, "crash-reset-graphics"));
        assertEquals(1.0f, prefs.getUiScale());
        click(node(CrashRecoveryPromptScreen.SCREEN_NAME, "crash-disable-mods"));
        assertTrue(new ModLibrary(dir.resolve("mods")).loadOrder().isEmpty());
        click(node(CrashRecoveryPromptScreen.SCREEN_NAME, "crash-export"));
        try (ZipFile zip = new ZipFile(dir.resolve("saves/diagnose.zip").toFile())) {
            assertTrue(new String(zip.getInputStream(zip.getEntry("crash.txt")).readAllBytes(),
                    StandardCharsets.UTF_8).contains("Absturz"));
            assertNotNull(zip.getEntry("mods.txt"));
            assertNotNull(zip.getEntry("preferences.json"));
        }
        click(node(CrashRecoveryPromptScreen.SCREEN_NAME, "crash-continue"));
        assertFalse(prompt.isVisible());
        app.close();
        assertFalse(Files.exists(dir.resolve("saves/" + CrashRecoveryPromptScreen.MARKER)), "sauberes Ende");
    }

    @Test
    void aRunThatEndsCleanlyShowsNoPrompt() throws IOException {
        System.setProperty("kagayaki.crashRecovery", "true");
        Path dir = project(tempDir.resolve("clean"), "");
        build(dir, EngineMode.STANDALONE_GAME);
        start();
        assertNull(screens.getScreen(CrashRecoveryPromptScreen.SCREEN_NAME));
        assertTrue(Files.exists(dir.resolve("saves/" + CrashRecoveryPromptScreen.MARKER)));
        app.close();
        assertNull(CrashRecoveryPromptScreen.markRunning(dir.resolve("saves")));
    }

    // ---------------------------------------------------------------- #1987

    @Test
    void everyCaptionPresetIsMeasuredInThePreview() throws IOException {
        game();
        screens.showScreen(PreferencesScreen.SCREEN_NAME);
        frames(1);
        click(findButton(screens.getScreen(PreferencesScreen.SCREEN_NAME).getRoot(), "Style …"));
        frames(2);
        assertTrue(visible("caption_styles"));
        Screen screen = screens.getScreen("caption_styles");
        for (CaptionStylePresetsBar.Preset preset : CaptionStylePresetsBar.Preset.values()) {
            click(find(screen.getRoot(), "caption-" + preset.name()));
            frames(2);
            CaptionStylePresetsBar bar = (CaptionStylePresetsBar) find(screen.getRoot(), "caption-" + preset.name())
                    .getParent().getParent();
            CaptionStylePresetsBar.Check check = bar.check();
            assertEquals(preset.lineHeight(), check.lineHeight(), 0.001f, preset.name());
            assertTrue(check.lineHeightOk(), preset + " " + check);
            assertTrue(check.marginOk(), preset + " " + check);
            assertEquals(preset.name(), session().getPreferencesState().getCaptionPreset());
            ClosedCaptionOverlayScreen overlay = (ClosedCaptionOverlayScreen) screens
                    .getScreen(ClosedCaptionOverlayScreen.SCREEN_NAME);
            assertEquals(preset.textColor(), overlay.getCaptionWidgets().get(0).getColorHex());
        }
    }

    // ---------------------------------------------------------------- #1988

    @Test
    void voiceSoloMutesAllOtherBusesAndRestoresTheExactLevels() throws IOException {
        game();
        play();
        PreferencesState prefs = session().getPreferencesState();
        prefs.setMasterVolume(0.83f);
        prefs.setMusicVolume(0.37f);
        prefs.setVoiceVolume(0.91f);
        prefs.setSoundVolume(0.53f);
        prefs.setUiVolume(0.29f);
        prefs.setAmbientVolume(0.61f);
        press(GLFW.GLFW_KEY_F5);
        assertTrue(visible(AudioBusQuickMixerHud.SCREEN_NAME));
        AudioEngine audio = app.getApi().requireService(AudioEngine.class);
        audio.playUiCue("tone:440", 1.0f, 0.0f, 1.0f, 1.0f, 0.0);
        audio.syncVolumesFromPreferences();
        frames(1);
        List<String> buses = List.of("music", "voice", "sound", "ambient", "ui");
        List<Float> before = buses.stream().map(bus -> audio.getChannel(bus).getChannelMixGain()).toList();
        assertTrue(before.stream().allMatch(gain -> gain > 0), before.toString());

        click(node(AudioBusQuickMixerHud.SCREEN_NAME, "mixer-solo-voice"));
        frames(3);
        for (int i = 0; i < buses.size(); i++) {
            AudioChannel channel = audio.getChannel(buses.get(i));
            assertEquals(buses.get(i).equals("voice") ? before.get(i) : 0.0f, channel.getChannelMixGain(),
                    buses.get(i));
        }
        click(node(AudioBusQuickMixerHud.SCREEN_NAME, "mixer-solo-voice"));
        frames(3);
        assertEquals(before, buses.stream().map(bus -> audio.getChannel(bus).getChannelMixGain()).toList());
        assertEquals(0.37f, prefs.getMusicVolume());

        click(node(AudioBusQuickMixerHud.SCREEN_NAME, "mixer-mute-master"));
        assertTrue(buses.stream().allMatch(bus -> audio.getChannel(bus).getChannelMixGain() == 0));
        click(node(AudioBusQuickMixerHud.SCREEN_NAME, "mixer-mute-master"));
        assertEquals(before, buses.stream().map(bus -> audio.getChannel(bus).getChannelMixGain()).toList());
        press(GLFW.GLFW_KEY_F5);
        assertFalse(visible(AudioBusQuickMixerHud.SCREEN_NAME));
    }
}
