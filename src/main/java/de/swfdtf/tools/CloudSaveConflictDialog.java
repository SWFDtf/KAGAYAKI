package de.swfdtf.tools;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.platform.CloudSaveProvider;
import de.swfdtf.platform.SaveVersion;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.HBox;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.VBox;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Modaler Auswahldialog für divergierende Cloud-Spielstände ({@code #5496}).
 *
 * <p>Zeigt Metadaten und hält die Vorschaubild-Bytes beider Versionen (lokal und Cloud) bereit;
 * die Vorauswahl folgt {@link CloudSaveProvider.ConflictRequest#preselected()}. Erst ein Klick auf
 * einen der beiden Auswahl-Buttons löst den Konflikt auf. Das Dekodieren und Zeichnen der
 * Vorschaubilder als OpenGL-Texturen ist noch nicht angebunden.</p>
 */
public final class CloudSaveConflictDialog extends Screen implements CloudSaveProvider.ConflictDialog {

    /** Fester Screen-Name des Konfliktdialogs. */
    public static final String SCREEN_NAME = "cloud_save_conflict_dialog";

    private final TextWidget headingWidget;
    private final TextWidget localSummaryWidget;
    private final TextWidget cloudSummaryWidget;
    private final TextButton keepLocalButton;
    private final TextButton useCloudButton;

    private CloudSaveProvider.ConflictRequest activeRequest;
    private CompletableFuture<CloudSaveProvider.Choice> pendingChoice;

    /**
     * Erzeugt den zunächst ausgeblendeten Konfliktdialog.
     */
    public CloudSaveConflictDialog() {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        setVisible(false);

        Frame card = new Frame();
        card.setBackgroundColorHex(ThemePalette.PANEL_SURFACE)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(2.0f)
                .setCornerRadius(10.0f)
                .setPadding(24.0f);

        VBox layout = new VBox();
        layout.setSpacing(14.0f).setFillWidth(true);

        headingWidget = new TextWidget("Spielstand-Konflikt");
        headingWidget.setFontSize(26.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        localSummaryWidget = new TextWidget("");
        localSummaryWidget.setFontSize(18.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        cloudSummaryWidget = new TextWidget("");
        cloudSummaryWidget.setFontSize(18.0f).setColorHex(ThemePalette.TEXT_PRIMARY);

        HBox buttons = new HBox();
        buttons.setSpacing(14.0f).setPreferredHeight(48.0f);
        keepLocalButton = new TextButton("Lokal behalten", () -> resolve(CloudSaveProvider.Choice.LOCAL));
        useCloudButton = new TextButton("Cloud übernehmen", () -> resolve(CloudSaveProvider.Choice.CLOUD));
        buttons.addChild(keepLocalButton);
        buttons.addChild(useCloudButton);

        layout.addChild(headingWidget);
        layout.addChild(localSummaryWidget);
        layout.addChild(cloudSummaryWidget);
        layout.addChild(buttons);
        card.addChild(layout);
        setRoot(card);
    }

    @Override
    public CompletableFuture<CloudSaveProvider.Choice> choose(CloudSaveProvider.ConflictRequest request) {
        Objects.requireNonNull(request, "request");
        this.activeRequest = request;
        this.pendingChoice = new CompletableFuture<>();

        headingWidget.setText("Spielstand-Konflikt: " + request.slot());
        localSummaryWidget.setText(formatSummary("Lokal", request.local()));
        cloudSummaryWidget.setText(formatSummary("Cloud", request.cloud()));
        keepLocalButton.setSelected(request.preselected() == CloudSaveProvider.Choice.LOCAL);
        useCloudButton.setSelected(request.preselected() == CloudSaveProvider.Choice.CLOUD);
        setVisible(true);
        return pendingChoice;
    }

    /**
     * Liefert die aktuelle Konfliktanfrage oder {@code null}, wenn kein Konflikt offen ist.
     *
     * @return aktive Anfrage oder {@code null}
     */
    public CloudSaveProvider.ConflictRequest getActiveRequest() {
        return activeRequest;
    }

    /**
     * Liefert die Vorschaubild-Bytes des lokalen Stands.
     *
     * @return Kopie der lokalen Vorschau-Bytes oder leeres Array ohne aktiven Konflikt
     */
    public byte[] getLocalPreviewBytes() {
        return activeRequest == null ? new byte[0] : activeRequest.local().preview();
    }

    /**
     * Liefert die Vorschaubild-Bytes des Cloud-Stands.
     *
     * @return Kopie der Cloud-Vorschau-Bytes oder leeres Array ohne aktiven Konflikt
     */
    public byte[] getCloudPreviewBytes() {
        return activeRequest == null ? new byte[0] : activeRequest.cloud().preview();
    }

    /**
     * Liefert die Zusammenfassung des lokalen Stands.
     *
     * @return Anzeigetext
     */
    public String getLocalSummaryText() {
        return localSummaryWidget.getText();
    }

    /**
     * Liefert die Zusammenfassung des Cloud-Stands.
     *
     * @return Anzeigetext
     */
    public String getCloudSummaryText() {
        return cloudSummaryWidget.getText();
    }

    /**
     * Liefert die Schaltfläche zum Behalten des lokalen Stands.
     *
     * @return Button
     */
    public TextButton getKeepLocalButton() {
        return keepLocalButton;
    }

    /**
     * Liefert die Schaltfläche zum Übernehmen des Cloud-Stands.
     *
     * @return Button
     */
    public TextButton getUseCloudButton() {
        return useCloudButton;
    }

    private void resolve(CloudSaveProvider.Choice choice) {
        CompletableFuture<CloudSaveProvider.Choice> future = pendingChoice;
        if (future == null || future.isDone()) {
            return;
        }
        setVisible(false);
        pendingChoice = null;
        future.complete(choice);
    }

    private static String formatSummary(String label, SaveVersion version) {
        String shortRevision = version.revision().substring(0, 8);
        return label + ": " + version.modified()
                + " | Rev " + shortRevision
                + " | Vorschau " + version.preview().length + " Bytes";
    }
}
