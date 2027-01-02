package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.liveops.InstallationId;
import de.swfdtf.liveops.PrivacyRequests;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Datenschutzmenü im Spiel ({@code #5829}) für Auskunft (Art. 15 DSGVO) und Löschung (Art. 17 DSGVO) über die
 * Ingest-API sowie Zurücksetzen der pseudonymen Installations-ID ({@code #5828}).
 */
public final class PrivacyMenuScreen extends Screen {

    /** Name des Bildschirms im {@link ScreenManager}. */
    public static final String SCREEN_NAME = "privacy_menu";

    /** Widget-ID des Export-Knopfs. */
    public static final String EXPORT_BUTTON_ID = "privacy-export";

    /** Widget-ID des Lösch-Knopfs. */
    public static final String DELETE_BUTTON_ID = "privacy-delete";

    /** Widget-ID des Status- und Ergebnisbereichs. */
    public static final String STATUS_TEXT_ID = "privacy-status";

    private final PrivacyRequests requests;
    private final InstallationId installationId;
    private final ScreenManager screenManager;
    private final TextWidget installationLabel;
    private final TextWidget statusText;
    private final TextButton exportButton;
    private final TextButton deleteButton;
    private final TextButton resetIdButton;
    private final TextButton backButton;
    private String lastExportPayload = "";
    private String lastDeleteResponse = "";

    /**
     * Erzeugt das Datenschutzmenü.
     *
     * @param requests       Datenschutzanfragen gegen die Ingest-API
     * @param installationId pseudonyme Installations-ID
     * @param screenManager  Screen-Manager (darf in isolierten Tests {@code null} sein)
     */
    public PrivacyMenuScreen(
            PrivacyRequests requests,
            InstallationId installationId,
            ScreenManager screenManager
    ) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 1, true);
        this.requests = Objects.requireNonNull(requests, "requests");
        this.installationId = Objects.requireNonNull(installationId, "installationId");
        this.screenManager = screenManager;

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(220.0f, 140.0f);

        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);

        VBox layout = new VBox().setSpacing(16.0f).setFillWidth(true);
        layout.addChild(UiMediaSupport.createTitleText("Datenschutz (DSGVO)", 32.0f));
        this.installationLabel = UiMediaSupport.createMutedText(formatInstallationLabel(), 18.0f);
        layout.addChild(this.installationLabel);

        HBox actions = new HBox().setSpacing(14.0f).setAlignCenterY(true);
        this.exportButton = UiMediaSupport.createActionButton(
                "Daten exportieren (Art. 15)", 280.0f, 44.0f, this::triggerExport);
        this.exportButton.setId(EXPORT_BUTTON_ID);
        this.deleteButton = UiMediaSupport.createActionButton(
                "Daten löschen (Art. 17)", 280.0f, 44.0f, this::triggerDelete);
        this.deleteButton.setId(DELETE_BUTTON_ID);
        this.resetIdButton = UiMediaSupport.createActionButton(
                "ID zurücksetzen", 200.0f, 44.0f, this::triggerResetId);
        this.resetIdButton.setId("privacy-reset-id");
        this.backButton = UiMediaSupport.createActionButton("Zurück", 140.0f, 44.0f, this::closeScreen);
        this.backButton.setId("privacy-back");

        actions.addChild(this.exportButton);
        actions.addChild(this.deleteButton);
        actions.addChild(this.resetIdButton);
        actions.addChild(this.backButton);
        layout.addChild(actions);

        this.statusText = UiMediaSupport.createMutedText("Bereit.", 18.0f);
        this.statusText.setId(STATUS_TEXT_ID);
        layout.addChild(this.statusText);

        card.addChild(layout);
        backdrop.addChild(card);
        setRoot(backdrop);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::closeScreen);
    }

    /**
     * Löst den Datenexport (Art. 15 DSGVO) aus.
     */
    public void triggerExport() {
        try {
            byte[] data = requests.requestExport();
            lastExportPayload = new String(data, StandardCharsets.UTF_8);
            statusText.setText("Export empfangen (" + data.length + " Bytes).");
        } catch (IOException ex) {
            statusText.setText("Export fehlgeschlagen: " + ex.getMessage());
        }
    }

    /**
     * Löst die Löschanfrage (Art. 17 DSGVO) aus.
     */
    public void triggerDelete() {
        try {
            byte[] response = requests.requestDeletion();
            lastDeleteResponse = new String(response, StandardCharsets.UTF_8);
            statusText.setText("Löschung bestätigt: " + lastDeleteResponse);
        } catch (IOException ex) {
            statusText.setText("Löschung fehlgeschlagen: " + ex.getMessage());
        }
    }

    /**
     * Erzeugt eine neue pseudonyme Installations-ID.
     */
    public void triggerResetId() {
        try {
            installationId.reset();
            installationLabel.setText(formatInstallationLabel());
            statusText.setText("Installations-ID zurückgesetzt.");
        } catch (IOException ex) {
            statusText.setText("Zurücksetzen fehlgeschlagen: " + ex.getMessage());
        }
    }

    /**
     * Liefert die zuletzt empfangenen Exportdaten.
     *
     * @return Export-JSON oder leer
     */
    public String getLastExportPayload() {
        return lastExportPayload;
    }

    /**
     * Liefert die letzte Bestätigung einer Löschanfrage.
     *
     * @return Serverantwort oder leer
     */
    public String getLastDeleteResponse() {
        return lastDeleteResponse;
    }

    /**
     * Liefert das Status-Widget.
     *
     * @return Status-Textwidget
     */
    public TextWidget getStatusText() {
        return statusText;
    }

    /**
     * Liefert den Export-Knopf.
     *
     * @return Export-Knopf
     */
    public TextButton getExportButton() {
        return exportButton;
    }

    /**
     * Liefert den Lösch-Knopf.
     *
     * @return Lösch-Knopf
     */
    public TextButton getDeleteButton() {
        return deleteButton;
    }

    private String formatInstallationLabel() {
        return "Pseudonyme Installations-ID: " + installationId.value();
    }

    private void closeScreen() {
        if (screenManager != null) {
            screenManager.hideScreen(SCREEN_NAME);
        } else {
            setVisible(false);
            onHide();
        }
    }
}
