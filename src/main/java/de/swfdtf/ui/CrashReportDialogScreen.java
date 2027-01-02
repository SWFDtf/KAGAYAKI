package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.liveops.ConsentGatedTransport;
import de.swfdtf.liveops.CrashDialogModel;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

/**
 * Absturzdialog mit Datenvorschau, optionalem Kommentarfeld und expliziter Wahl „Senden“ oder „Verwerfen“
 * ({@code #5833}). Ohne Klick auf „Senden“ verlässt kein Bericht das Gerät.
 */
public final class CrashReportDialogScreen extends Screen {

    /** Name des Bildschirms im {@link ScreenManager}. */
    public static final String SCREEN_NAME = "crash_report_dialog";

    /** Widget-ID der Datenvorschau. */
    public static final String PREVIEW_TEXT_ID = "crash-dialog-preview";

    /** Widget-ID des optionalen Kommentarfelds. */
    public static final String COMMENT_INPUT_ID = "crash-dialog-comment";

    /** Widget-ID des Senden-Knopfs. */
    public static final String SEND_BUTTON_ID = "crash-dialog-send";

    /** Widget-ID des Verwerfen-Knopfs. */
    public static final String DISCARD_BUTTON_ID = "crash-dialog-discard";

    private final CrashDialogModel model;
    private final ConsentGatedTransport gate;
    private final ScreenManager screenManager;
    private final TextWidget previewText;
    private final TextInput commentInput;
    private final TextButton sendButton;
    private final TextButton discardButton;
    private final TextWidget statusText;
    private boolean decided;
    private boolean sent;
    private boolean discarded;

    /**
     * Erzeugt den Absturzdialog für ein {@link CrashDialogModel}.
     *
     * @param model         Zustandsmodell mit Bericht und Kommentar
     * @param gate          Einwilligungs-Schranke für den Versand
     * @param screenManager Screen-Manager (darf in Tests {@code null} sein)
     */
    public CrashReportDialogScreen(
            CrashDialogModel model,
            ConsentGatedTransport gate,
            ScreenManager screenManager
    ) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 10, true);
        this.model = Objects.requireNonNull(model, "model");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.screenManager = screenManager;

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(180.0f, 100.0f);

        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);

        VBox layout = new VBox().setSpacing(14.0f).setFillWidth(true);
        layout.addChild(UiMediaSupport.createTitleText("Absturzbericht senden?", 30.0f));
        layout.addChild(UiMediaSupport.createMutedText(
                "Vorschau der exakt zu übertragenden Daten:", 18.0f));

        Viewport previewScroll = new Viewport();
        previewScroll.setPreferredSize(1100.0f, 320.0f);
        this.previewText = new TextWidget(safePreview());
        this.previewText.setId(PREVIEW_TEXT_ID);
        this.previewText.setFontSize(16.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        previewScroll.addChild(this.previewText);
        layout.addChild(previewScroll);

        layout.addChild(UiMediaSupport.createMutedText("Optionaler Kommentar:", 18.0f));
        this.commentInput = new TextInput("", this::updateComment);
        this.commentInput.setId(COMMENT_INPUT_ID);
        this.commentInput.setPreferredSize(900.0f, 42.0f);
        this.commentInput.setPlaceholder("Was ist unmittelbar vor dem Absturz passiert?");
        layout.addChild(this.commentInput);

        HBox buttons = new HBox().setSpacing(16.0f).setAlignCenterY(true);
        this.sendButton = UiMediaSupport.createActionButton("Senden", 200.0f, 46.0f, this::send);
        this.sendButton.setId(SEND_BUTTON_ID);
        this.discardButton = UiMediaSupport.createActionButton("Verwerfen", 200.0f, 46.0f, this::discard);
        this.discardButton.setId(DISCARD_BUTTON_ID);
        buttons.addChild(this.sendButton);
        buttons.addChild(this.discardButton);
        layout.addChild(buttons);

        this.statusText = UiMediaSupport.createMutedText("", 16.0f);
        layout.addChild(this.statusText);

        card.addChild(layout);
        backdrop.addChild(card);
        setRoot(backdrop);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::discard);
    }

    /**
     * Aktualisiert den optionalen Kommentar und die Datenvorschau, ohne etwas zu senden.
     *
     * @param text eingegebener Kommentar
     */
    public void updateComment(String text) {
        model.setComment(text);
        if (!Objects.equals(commentInput.getText(), text != null ? text : "")) {
            commentInput.setText(text != null ? text : "");
        }
        previewText.setText(safePreview());
    }

    /**
     * Sendet den Bericht über die Einwilligungs-Schranke und schließt den Dialog.
     */
    public void send() {
        if (decided) {
            return;
        }
        decided = true;
        try {
            Optional<byte[]> reply = model.choose(CrashDialogModel.Choice.SEND, gate);
            sent = reply.isPresent();
            statusText.setText(sent ? "Absturzbericht gesendet." : "Kein Versand ohne Einwilligung.");
        } catch (IOException ex) {
            sent = false;
            statusText.setText("Versand fehlgeschlagen: " + ex.getMessage());
        }
        closeDialog();
    }

    /**
     * Verwirft den Bericht ohne Netzwerkzugriff und schließt den Dialog.
     */
    public void discard() {
        if (decided) {
            return;
        }
        decided = true;
        discarded = true;
        try {
            model.choose(CrashDialogModel.Choice.DISCARD, gate);
        } catch (IOException ignored) {
            // DISCARD greift nicht auf den Transport zu.
        }
        statusText.setText("Absturzbericht verworfen.");
        closeDialog();
    }

    /**
     * Liefert die aktuell im Dialog angezeigte Datenvorschau.
     *
     * @return Vorschau-Textwidget
     */
    public TextWidget getPreviewText() {
        return previewText;
    }

    /**
     * Liefert das Kommentar-Eingabefeld.
     *
     * @return Texteingabe
     */
    public TextInput getCommentInput() {
        return commentInput;
    }

    /**
     * Liefert den Senden-Knopf.
     *
     * @return Senden-Knopf
     */
    public TextButton getSendButton() {
        return sendButton;
    }

    /**
     * Liefert den Verwerfen-Knopf.
     *
     * @return Verwerfen-Knopf
     */
    public TextButton getDiscardButton() {
        return discardButton;
    }

    /**
     * Gibt an, ob der Bericht erfolgreich übertragen wurde.
     *
     * @return {@code true} nach erfolgreichem Versand
     */
    public boolean isSent() {
        return sent;
    }

    /**
     * Gibt an, ob der Bericht verworfen wurde.
     *
     * @return {@code true} nach Klick auf „Verwerfen“ oder {@code Escape}
     */
    public boolean isDiscarded() {
        return discarded;
    }

    private String safePreview() {
        try {
            return model.previewText();
        } catch (IOException ex) {
            return "";
        }
    }

    private void closeDialog() {
        if (screenManager != null) {
            screenManager.hideScreen(SCREEN_NAME);
        } else {
            setVisible(false);
            onHide();
        }
    }
}
