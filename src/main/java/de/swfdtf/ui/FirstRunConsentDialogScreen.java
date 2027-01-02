package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.liveops.ConsentCategory;
import de.swfdtf.liveops.ConsentManager;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Gleichwertiger Erststart-Einwilligungsdialog ({@code #5852}): zeigt „Ablehnen“ und „Zustimmen“ exakt gleich groß
 * und gleich prominent gestaltet, ohne vorausgewählte Opt-in-Optionen.
 */
public final class FirstRunConsentDialogScreen extends Screen {

    /** Name des Bildschirms im {@link ScreenManager}. */
    public static final String SCREEN_NAME = "first_run_consent";

    /** Widget-ID der Ablehnen-Schaltfläche. */
    public static final String DECLINE_BUTTON_ID = "consent-decline";

    /** Widget-ID der Zustimmen-Schaltfläche. */
    public static final String ACCEPT_BUTTON_ID = "consent-accept";

    /** Einheitliche Breite beider Entscheidungsschaltflächen in logischen Pixeln. */
    public static final float BUTTON_WIDTH = 240.0f;

    /** Einheitliche Höhe beider Entscheidungsschaltflächen in logischen Pixeln. */
    public static final float BUTTON_HEIGHT = 48.0f;

    private final ConsentManager consent;
    private final ScreenManager screenManager;
    private final LongSupplier clockMillis;
    private final Map<ConsentCategory, Checkbox> categoryChecks = new EnumMap<>(ConsentCategory.class);
    private final TextButton declineButton;
    private final TextButton acceptButton;
    private boolean completed;

    /**
     * Erzeugt den Erststart-Einwilligungsdialog mit Systemuhr.
     *
     * @param consent       Einwilligungsverwaltung
     * @param screenManager Screen-Manager (darf in isolierten Tests {@code null} sein)
     */
    public FirstRunConsentDialogScreen(ConsentManager consent, ScreenManager screenManager) {
        this(consent, screenManager, System::currentTimeMillis);
    }

    /**
     * Erzeugt den Erststart-Einwilligungsdialog mit austauschbarer Zeitquelle.
     *
     * @param consent       Einwilligungsverwaltung
     * @param screenManager Screen-Manager (darf in isolierten Tests {@code null} sein)
     * @param clockMillis   Zeitquelle für den Zustimmungszeitpunkt
     */
    public FirstRunConsentDialogScreen(
            ConsentManager consent,
            ScreenManager screenManager,
            LongSupplier clockMillis
    ) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 20, true);
        this.consent = Objects.requireNonNull(consent, "consent");
        this.screenManager = screenManager;
        this.clockMillis = Objects.requireNonNull(clockMillis, "clockMillis");

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(260.0f, 160.0f);

        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);

        VBox content = new VBox().setSpacing(16.0f).setFillWidth(true);
        content.addChild(UiMediaSupport.createTitleText("Datenschutz & optionale Dienste", 30.0f));
        content.addChild(UiMediaSupport.createMutedText(
                "Alle Kategorien sind freiwillig und standardmäßig deaktiviert.", 18.0f));

        for (ConsentCategory category : ConsentCategory.values()) {
            Checkbox box = new Checkbox(labelFor(category));
            box.setId("consent-option-" + category.name());
            box.setChecked(false);
            box.setPreferredSize(560.0f, 38.0f);
            categoryChecks.put(category, box);
            content.addChild(box);
        }

        HBox actions = new HBox().setSpacing(24.0f).setAlignCenterY(true);
        this.declineButton = createEqualButton("Ablehnen", DECLINE_BUTTON_ID, this::declineAll);
        this.acceptButton = createEqualButton("Zustimmen", ACCEPT_BUTTON_ID, this::acceptSelection);
        actions.addChild(this.declineButton);
        actions.addChild(this.acceptButton);
        content.addChild(actions);

        card.addChild(content);
        backdrop.addChild(card);
        setRoot(backdrop);
    }

    private static TextButton createEqualButton(String label, String id, Runnable action) {
        TextButton btn = new TextButton(label, action);
        btn.setId(id);
        btn.setPreferredSize(BUTTON_WIDTH, BUTTON_HEIGHT);
        btn.setFontSize(TextButton.DEFAULT_FONT_SIZE);
        btn.setBackgroundColorHex(ThemePalette.ELEVATED);
        btn.setBorderColorHex(ThemePalette.BORDER);
        btn.setBorderThickness(1.5f);
        btn.setCornerRadius(TextButton.DEFAULT_CORNER_RADIUS);
        return btn;
    }

    private static String labelFor(ConsentCategory category) {
        return switch (category) {
            case TELEMETRY -> "Anonyme Nutzungs- und Leistungsdaten (Telemetrie)";
            case CRASH_REPORTS -> "Absturzberichte zur Fehleranalyse";
            case ANNOUNCEMENTS -> "Signierter Neuigkeiten-Feed im Hauptmenü";
        };
    }

    /**
     * Lehnt alle optionalen Kategorien ab und schließt den Dialog.
     */
    public void declineAll() {
        for (Checkbox check : categoryChecks.values()) {
            check.setChecked(false);
        }
        consent.revokeAll();
        completed = true;
        closeDialog();
    }

    /**
     * Übernimmt ausschließlich die ausdrücklich angehakten Kategorien und schließt den Dialog.
     */
    public void acceptSelection() {
        long now = clockMillis.getAsLong();
        for (Map.Entry<ConsentCategory, Checkbox> entry : categoryChecks.entrySet()) {
            if (entry.getValue().isChecked()) {
                consent.grant(entry.getKey(), now);
            } else {
                consent.revoke(entry.getKey());
            }
        }
        completed = true;
        closeDialog();
    }

    /**
     * Liefert die unveränderliche Zuordnung der Kategorie-Checkboxen.
     *
     * @return Checkboxen je Kategorie
     */
    public Map<ConsentCategory, Checkbox> getCategoryCheckboxes() {
        return Collections.unmodifiableMap(categoryChecks);
    }

    /**
     * Liefert die Ablehnen-Schaltfläche.
     *
     * @return Ablehnen-Schaltfläche
     */
    public TextButton getDeclineButton() {
        return declineButton;
    }

    /**
     * Liefert die Zustimmen-Schaltfläche.
     *
     * @return Zustimmen-Schaltfläche
     */
    public TextButton getAcceptButton() {
        return acceptButton;
    }

    /**
     * Gibt an, ob der Dialog abgeschlossen wurde.
     *
     * @return {@code true} nach Zustimmung oder Ablehnung
     */
    public boolean isCompleted() {
        return completed;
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
