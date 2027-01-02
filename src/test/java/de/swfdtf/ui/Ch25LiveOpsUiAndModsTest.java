package de.swfdtf.ui;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.liveops.ConsentCategory;
import de.swfdtf.liveops.ConsentGatedTransport;
import de.swfdtf.liveops.ConsentManager;
import de.swfdtf.liveops.CrashDialogModel;
import de.swfdtf.liveops.CrashReport;
import de.swfdtf.liveops.EventStore;
import de.swfdtf.liveops.HttpLiveOpsTransport;
import de.swfdtf.liveops.IngestPipeline;
import de.swfdtf.liveops.IngestServer;
import de.swfdtf.liveops.InstallationId;
import de.swfdtf.liveops.LiveOpsRequest;
import de.swfdtf.liveops.LiveOpsTransport;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.liveops.ModOverlay;
import de.swfdtf.liveops.PrivacyRequests;
import de.swfdtf.liveops.TelemetryEvents;
import de.swfdtf.liveops.TelemetryRecorder;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.mockito.ArgumentCaptor;

import java.io.StringReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Akzeptanztests für die UI- und Mod-Integrationen aus Kapitel 25:
 * {@code #5829}, {@code #5833}, {@code #5844}, {@code #5850}, {@code #5852}.
 */
class Ch25LiveOpsUiAndModsTest {

    @TempDir
    Path tmp;

    /**
     * Akzeptanz {@code #5829} (UI-Datenschutzmenü): Export und Löschung direkt über {@link PrivacyMenuScreen}
     * leeren alle Ereignisse der Installations-ID auf dem Ingest-Server.
     */
    @Test
    void privacyMenuScreenExportsAndDeletesServerEvents() throws Exception {
        EventStore.MemoryStore store = new EventStore.MemoryStore();
        try (IngestServer server = new IngestServer(new IngestPipeline(store), 0)) {
            HttpLiveOpsTransport http = new HttpLiveOpsTransport(
                    URI.create("http://127.0.0.1:" + server.port() + "/"), Duration.ofSeconds(5));
            InstallationId id = InstallationId.loadOrCreate(tmp.resolve("install-id.txt"));
            ConsentManager consent = new ConsentManager(1);
            consent.grant(ConsentCategory.TELEMETRY, 1000L);
            TelemetryRecorder recorder = new TelemetryRecorder(new ConsentGatedTransport(consent, http), id);
            assertTrue(recorder.record(new TelemetryEvents.SessionEnd(9_000L)));
            assertEquals(1, store.findByInstallationId(id.value()).size());

            ScreenManager screens = new ScreenManager();
            PrivacyMenuScreen screen = new PrivacyMenuScreen(new PrivacyRequests(http, id), id, screens);
            screens.registerScreen(screen);
            screens.showScreen(screen);

            screen.getExportButton().getOnClick().run();
            assertTrue(screen.getLastExportPayload().contains(id.value()));
            assertTrue(screen.getLastExportPayload().contains("session_end"));

            screen.getDeleteButton().getOnClick().run();
            assertTrue(screen.getLastDeleteResponse().contains("\"deleted\":1"));
            assertTrue(store.findByInstallationId(id.value()).isEmpty());
        }
    }

    /**
     * Akzeptanz {@code #5833}: Absturzdialog zeigt exakt die zu sendenden Daten samt Kommentar; ohne Klick auf
     * „Senden“ (auch bei Vorschau, Kommentareingabe oder „Verwerfen“) wird kein Bericht übertragen.
     */
    @Test
    void crashReportDialogTransmitsNothingWithoutClickingSend() throws Exception {
        CrashReport report = new CrashReport(
                42L, CrashReport.Kind.UNCAUGHT_EXCEPTION, "", 9_000L, "1.5.0", "21", "Linux", "amd64",
                "main", "java.lang.IllegalStateException: boom", "stack",
                List.of("ch02.vjava:118 chapter2"), List.of("INFO start"));

        LiveOpsTransport mockNet = mock(LiveOpsTransport.class);
        when(mockNet.exchange(any())).thenReturn("ok".getBytes(StandardCharsets.UTF_8));
        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.CRASH_REPORTS, 1000L);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, mockNet);

        ScreenManager screens = new ScreenManager();
        CrashDialogModel discardModel = new CrashDialogModel(report);
        CrashReportDialogScreen discardDialog = new CrashReportDialogScreen(discardModel, gate, screens);
        screens.registerScreen(discardDialog);
        screens.showScreen(discardDialog);

        discardDialog.updateComment("Beim Öffnen der Karte abgestürzt");
        assertEquals(discardModel.previewText(), discardDialog.getPreviewText().getText());
        Properties preview = new Properties();
        preview.load(new StringReader(discardDialog.getPreviewText().getText()));
        assertEquals("ch02.vjava:118 chapter2", preview.getProperty("scriptStack.0"));
        assertEquals("Beim Öffnen der Karte abgestürzt", preview.getProperty("userComment"));
        verifyNoInteractions(mockNet);

        discardDialog.getDiscardButton().getOnClick().run();
        assertTrue(discardDialog.isDiscarded());
        assertFalse(discardDialog.isSent());
        verifyNoInteractions(mockNet);

        // Zweiter Dialog: Klick auf „Senden“ überträgt exakt die angezeigten Vorschaudaten.
        CrashReportDialogScreen sendDialog = new CrashReportDialogScreen(
                new CrashDialogModel(report), gate, screens);
        sendDialog.updateComment("Reproduzierbar im Kapitel 2");
        String shownPreview = sendDialog.getPreviewText().getText();
        verifyNoInteractions(mockNet);

        sendDialog.getSendButton().getOnClick().run();
        assertTrue(sendDialog.isSent());
        ArgumentCaptor<LiveOpsRequest> captor = ArgumentCaptor.forClass(LiveOpsRequest.class);
        verify(mockNet, times(1)).exchange(captor.capture());
        assertEquals(shownPreview, new String(captor.getValue().body(), StandardCharsets.UTF_8));
    }

    /**
     * Akzeptanz {@code #5844}: Mod ersetzt ein Hintergrundbild über das virtuelle Dateisystem ohne Originaländerung;
     * Deaktivieren stellt das Original sofort wieder her.
     */
    @Test
    void modOverlayReplacesBackgroundAndDisablingRestoresOriginalImmediately() throws Exception {
        Path project = Files.createDirectories(tmp.resolve("overlay-game"));
        String relBg = "assets/images/bg/room.png";
        Path originalBg = project.resolve(relBg);
        byte[] bluePixels = solidRgba(4, 4, 0, 0, 255, 255);
        byte[] redPixels = solidRgba(4, 4, 255, 0, 0, 255);
        TextureManager.writePng(originalBg, 4, 4, bluePixels);
        byte[] originalFileBytes = Files.readAllBytes(originalBg);

        Path modsRoot = Files.createDirectories(tmp.resolve("mods"));
        Path modDir = Files.createDirectories(modsRoot.resolve("red_bg"));
        Files.writeString(modDir.resolve("mod.toml"),
                "id = \"red_bg\"\nname = \"Roter Hintergrund\"\nversion = \"1.0.0\"\n",
                StandardCharsets.UTF_8);
        TextureManager.writePng(modDir.resolve(relBg), 4, 4, redPixels);

        VirtualFileSystem vfs = new VirtualFileSystem()
                .mount(VirtualFileSystem.RES, new DirectoryVfsSource(project, false));
        ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
        ModLibrary library = new ModLibrary(modsRoot);

        TextureManager textures = new TextureManager(project);
        textures.setPathOverlay(overlay.pathOverlay(project));
        SceneController scene = new SceneController(new SceneGraph(), textures, textures.getLogger(), project, false);
        overlay.addChangeListener(scene::refreshActiveAssets);

        scene.setScene(relBg, null);
        assertEquals(originalBg.toAbsolutePath().normalize(), scene.getEffectiveBackgroundPath());

        // Mod aktivieren → Hintergrund wird sofort auf Mod-PNG umgelenkt, Original bleibt unverändert.
        overlay.apply(library.loadOrder());
        assertEquals(modDir.resolve(relBg).toAbsolutePath().normalize(), scene.getEffectiveBackgroundPath());
        assertArrayEquals(redPixels, TextureManager.readImageFileRgba(scene.getEffectiveBackgroundPath(), null));
        assertArrayEquals(Files.readAllBytes(modDir.resolve(relBg)), vfs.read("res://" + relBg));
        assertArrayEquals(originalFileBytes, Files.readAllBytes(originalBg),
                "Originaldatei darf nie verändert werden");

        // Mod deaktivieren → Original wird sofort wiederhergestellt (ohne Neustart / erneutes setScene).
        library.setEnabled("red_bg", false);
        overlay.apply(library.loadOrder());
        assertEquals(originalBg.toAbsolutePath().normalize(), scene.getEffectiveBackgroundPath());
        assertArrayEquals(bluePixels, TextureManager.readImageFileRgba(scene.getEffectiveBackgroundPath(), null));
        assertArrayEquals(originalFileBytes, vfs.read("res://" + relBg));
    }

    /**
     * Akzeptanz {@code #5850}: Speichert aktive Mods samt Versionen im Spielstand und zeigt beim Laden mit fehlendem
     * Mod eine Warnung mit dem Mod-Namen im {@link SaveLoadScreen}.
     */
    @Test
    void saveLoadScreenWarnsWithMissingModNameWhenLoadingIncompatibleSave() throws Exception {
        Path project = Files.createDirectories(tmp.resolve("save-mods-game"));
        Files.writeString(project.resolve("main.vjava"), """
                label start:
                    "Erste Zeile"
                    "Zweite Zeile"
                    return
                """, StandardCharsets.UTF_8);

        VJavaAst.ProjectAst ast = ProjectScanner.scan(project);
        EngineAPI api = new EngineAPI(EngineConfig.defaults());
        ScriptSession session = new ScriptSession(ast, api);
        AtomicReference<List<SaveSlotData.SavedMod>> activeMods = new AtomicReference<>(List.of(
                new SaveSlotData.SavedMod("winter_bg", "1.2.0", "Winter-Hintergründe")));
        session.setActiveModsSupplier(activeMods::get);

        session.start();
        assertEquals("Erste Zeile", session.getRuntime().getActiveDialogue().interpolatedText());

        ScreenManager screens = new ScreenManager();
        SaveLoadScreen saveLoad = new SaveLoadScreen(session, screens);
        screens.registerScreen(saveLoad);

        // Spielstand mit aktivem Mod speichern.
        saveLoad.setMode(SaveLoadScreen.Mode.SAVE);
        saveLoad.handleSlotAction("slot_1");
        assertEquals(1, session.getSaveManager().readSlotActiveMods("slot_1").size());

        // Weitergehen und Mod entfernen.
        session.getRuntime().advance();
        assertEquals("Zweite Zeile", session.getRuntime().getActiveDialogue().interpolatedText());
        activeMods.set(List.of());

        // Laden mit fehlendem Mod muss warnen und darf nicht still laden.
        saveLoad.setMode(SaveLoadScreen.Mode.LOAD);
        saveLoad.handleSlotAction("slot_1");

        assertTrue(saveLoad.getModWarningBox().isVisible(), "Mod-Warnung muss sichtbar sein");
        assertEquals(1, saveLoad.getActiveModWarnings().size());
        assertTrue(saveLoad.getActiveModWarnings().get(0).contains("Winter-Hintergründe"),
                "Warnung muss den Mod-Namen nennen: " + saveLoad.getActiveModWarnings());
        List<TextWidget> warningWidgets = collectById(saveLoad.getRoot(), SaveModMismatchPanel.WARNING_ID);
        assertEquals(1, warningWidgets.size());
        assertTrue(warningWidgets.get(0).getText().contains("Winter-Hintergründe"));
        assertEquals("Zweite Zeile", session.getRuntime().getActiveDialogue().interpolatedText(),
                "vor Bestätigung darf der Spielstand noch nicht geladen sein");

        // Nach Bestätigung („Trotzdem laden“) wird der Spielstand geladen.
        saveLoad.confirmModMismatchLoad();
        assertFalse(saveLoad.getModWarningBox().isVisible());
        assertEquals("Erste Zeile", session.getRuntime().getActiveDialogue().interpolatedText());
    }

    /**
     * Akzeptanz {@code #5852}: Gleichwertiger Erststart-Einwilligungsdialog zeigt Zustimmung und Ablehnung gleich groß
     * und gleich prominent ohne vorausgewählte Optionen und mit fairer Fokusreihenfolge.
     */
    @Test
    void firstRunConsentDialogHasEqualButtonSizesAndFairFocusOrder() {
        ConsentManager consent = new ConsentManager(1);
        ScreenManager screens = new ScreenManager();
        screens.setLogicalSize(1920.0f, 1080.0f);

        FirstRunConsentDialogScreen dialog = new FirstRunConsentDialogScreen(consent, screens, () -> 123_456L);
        screens.registerScreen(dialog);
        screens.showScreen(dialog);
        dialog.layout(1920.0f, 1080.0f);

        // Keine vorausgewählten Optionen.
        for (ConsentCategory category : ConsentCategory.values()) {
            Checkbox check = dialog.getCategoryCheckboxes().get(category);
            assertNotNull(check);
            assertFalse(check.isChecked(), "Option darf nicht vorausgewählt sein: " + category);
            assertFalse(consent.isGranted(category));
        }

        // Identische Größe und identische visuelle Prominenz beider Schaltflächen.
        TextButton decline = dialog.getDeclineButton();
        TextButton accept = dialog.getAcceptButton();
        assertEquals(FirstRunConsentDialogScreen.BUTTON_WIDTH, decline.getBounds().width(), 0.01f);
        assertEquals(FirstRunConsentDialogScreen.BUTTON_HEIGHT, decline.getBounds().height(), 0.01f);
        assertEquals(decline.getBounds().width(), accept.getBounds().width(), 0.01f);
        assertEquals(decline.getBounds().height(), accept.getBounds().height(), 0.01f);
        assertEquals(decline.getBackgroundColorHex(), accept.getBackgroundColorHex());
        assertEquals(decline.getBorderColorHex(), accept.getBorderColorHex());
        assertEquals(decline.getBorderThickness(), accept.getBorderThickness(), 0.001f);
        assertEquals(decline.getFontSize(), accept.getFontSize(), 0.001f);

        // Tab-Fokusreihenfolge durchläuft erst alle Kategorie-Checkboxen, dann Ablehnen, dann Zustimmen.
        List<UiNode> visited = new ArrayList<>();
        int expectedFocusables = ConsentCategory.values().length + 2;
        for (int i = 0; i < expectedFocusables; i++) {
            screens.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
            visited.add(screens.getFocusedNode());
        }
        assertSame(decline, visited.get(expectedFocusables - 2));
        assertSame(accept, visited.get(expectedFocusables - 1));

        // Auswahl nur einer Kategorie + Zustimmen erteilt exakt diese Kategorie.
        dialog.getCategoryCheckboxes().get(ConsentCategory.TELEMETRY).toggle();
        accept.getOnClick().run();
        assertTrue(dialog.isCompleted());
        assertTrue(consent.isGranted(ConsentCategory.TELEMETRY));
        assertFalse(consent.isGranted(ConsentCategory.CRASH_REPORTS));
        assertFalse(consent.isGranted(ConsentCategory.ANNOUNCEMENTS));
        assertEquals(123_456L, consent.grantedAtMillis(ConsentCategory.TELEMETRY));
    }

    private static byte[] solidRgba(int width, int height, int r, int g, int b, int a) {
        byte[] data = new byte[width * height * 4];
        for (int i = 0; i < data.length; i += 4) {
            data[i] = (byte) r;
            data[i + 1] = (byte) g;
            data[i + 2] = (byte) b;
            data[i + 3] = (byte) a;
        }
        return data;
    }

    private static List<TextWidget> collectById(UiNode node, String id) {
        List<TextWidget> result = new ArrayList<>();
        if (node == null) {
            return result;
        }
        if (node instanceof TextWidget text && id.equals(node.getId())) {
            result.add(text);
        }
        for (UiNode child : node.getChildren()) {
            result.addAll(collectById(child, id));
        }
        return result;
    }
}
