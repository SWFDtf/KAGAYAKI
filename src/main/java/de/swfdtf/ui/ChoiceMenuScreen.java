package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.PreferencesState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Branching choice menu overlay screen ({@code Z = 300}) rendering {@link ScriptRuntime.MenuPrompt}
 * options, hiding invisible options, graying out disabled options, and displaying a live {@link Bar}
 * countdown timer for timed choices.
 */
public class ChoiceMenuScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "choice_menu";

    /** Ab dieser Anzahl sichtbarer Optionen ordnet das Querformat die Liste zweispaltig an. */
    public static final int LONG_LIST_THRESHOLD = 4;

    private final ScriptSession session;
    private final Fixed rootContainer;
    private final Frame cardFrame;
    private final VBox layoutBox;
    private static final float MAX_CARD_HEIGHT = 1000.0f;
    private final Viewport optionsViewport;
    private FontManager fontManager;
    private String fittedFor = "";
    private final TextWidget captionLabel;
    private final Bar timeoutBar;
    private final FlexBox optionsContainer;
    private final List<TextButton> optionButtons = new ArrayList<>();
    private final Map<Integer, String> disabledReasons = new HashMap<>();
    private final Map<Integer, String> choiceBadges = new HashMap<>();

    private final Map<Integer, List<ChoiceStatPreviewBadge.Effect>> statPreviews = new HashMap<>();
    private PreferencesState statHintPreferences = new PreferencesState();

    private ScriptRuntime.MenuPrompt lastPrompt;
    private boolean numericHotkeysEnabled = true;
    private PersistentAccess choiceHistoryStore;
    private String currentHistoryLabel = "";
    private java.util.function.BiConsumer<java.util.List<String>, String> choiceListener = (options, picked) -> { };

    /**
     * Creates a {@code ChoiceMenuScreen} bound to {@code session}.
     *
     * @param session active script session
     */
    public ChoiceMenuScreen(ScriptSession session) {
        super(SCREEN_NAME, SceneLayer.Z_OVERLAY, false);
        this.session = Objects.requireNonNull(session, "session must not be null");

        this.rootContainer = new Fixed();
        this.cardFrame = new Frame();
        UiMediaSupport.styleModalCard(this.cardFrame);
        this.cardFrame.setBackgroundColorHex(ThemePalette.PANEL_GLASS);

        this.layoutBox = new VBox();
        this.layoutBox.setSpacing(14.0f);
        this.layoutBox.setFillWidth(true);

        this.captionLabel = UiMediaSupport.createTitleText("", 26.0f);
        this.captionLabel.setVisible(false);

        this.timeoutBar = new Bar(0.0f, 1.0f);
        this.timeoutBar.setPreferredHeight(12.0f);
        this.timeoutBar.setFillColorHex(ThemePalette.WARNING);
        this.timeoutBar.setVisible(false);

        this.optionsContainer = new FlexBox();
        this.optionsContainer.getStyle()
                .direction(FlexLayoutSolver.Direction.ROW)
                .wrap(FlexLayoutSolver.Wrap.WRAP)
                .gap(12.0f, 12.0f);

        this.layoutBox.addChild(captionLabel);
        this.layoutBox.addChild(timeoutBar);
        // #2701: Passen die Optionen bei großer Schrift nicht mehr auf die Karte, rollt die Liste.
        this.optionsViewport = new Viewport();
        this.optionsViewport.addChild(optionsContainer);
        this.layoutBox.addChild(optionsViewport);
        this.cardFrame.addChild(layoutBox);
        // Zentrierte Karte; im Hochformat (#1846) 92 % der Breite statt fester 900 Pixel.
        this.cardFrame.setPreferredSize(900.0f, 520.0f);
        this.rootContainer.addChild(cardFrame);
        this.rootContainer.setChildAlignment(cardFrame,
                new Fixed.AlignmentSpec(0.0f, 0.0f, 0.5f, 0.5f, false, false, true, true));
        this.cardFrame.setResponsiveRules(List.of(UiResponsive.Rule.media("(orientation: portrait)",
                Map.of("width", "92%"))));

        setRoot(this.rootContainer);
    }

    @Override
    public void onShow() {
        syncFromRuntime(true);
    }

    @Override
    public void update(double dt) {
        if (!isVisible()) {
            return;
        }
        syncFromRuntime(false);
        // #2701: Schriftgröße oder Lesbarkeitsschrift im laufenden Spiel gewechselt: Höhen sofort neu.
        if (lastPrompt != null && !metricsKey().equals(fittedFor)) {
            fitHeights();
        }
        super.update(dt);
    }

    /**
     * Rebuilds visible choice buttons and updates the countdown {@link Bar} from {@link ScriptRuntime#getActiveMenu()}.
     *
     * @param forceRebuild {@code true} to force button reconstruction
     */
    public void syncFromRuntime(boolean forceRebuild) {
        ScriptRuntime.MenuPrompt prompt = session.getRuntime().getActiveMenu();
        if (prompt == null) {
            if (lastPrompt != null || forceRebuild) {
                lastPrompt = null;
                optionsContainer.clearChildren();
                optionButtons.clear();
                captionLabel.setVisible(false);
                timeoutBar.setVisible(false);
            }
            return;
        }

        if (prompt.timeoutSeconds() != null && prompt.timeoutSeconds() > 0.0) {
            timeoutBar.setVisible(true);
            float maxSec = prompt.timeoutSeconds().floatValue();
            float remSec = (float) Math.max(0.0, prompt.remainingSeconds());
            timeoutBar.setRange(maxSec);
            timeoutBar.setValue(remSec);
            timeoutBar.setFillColorHex((remSec / maxSec) <= 0.25f ? ThemePalette.ERROR : ThemePalette.WARNING);
        } else {
            timeoutBar.setVisible(false);
        }

        boolean structureChanged = forceRebuild || lastPrompt == null
                || !Objects.equals(lastPrompt.caption(), prompt.caption())
                || !Objects.equals(lastPrompt.options(), prompt.options());

        lastPrompt = prompt;
        if (!structureChanged) {
            return;
        }

        if (prompt.caption() != null && !prompt.caption().isBlank()) {
            captionLabel.setText(prompt.caption());
            captionLabel.setVisible(true);
        } else {
            captionLabel.setText("");
            captionLabel.setVisible(false);
        }

        optionsContainer.clearChildren();
        optionButtons.clear();

        int visibleCount = (int) prompt.options().stream().filter(ScriptRuntime.ChoiceOption::visible).count();
        for (ScriptRuntime.ChoiceOption opt : prompt.options()) {
            if (!opt.visible()) {
                continue;
            }
            String badge = choiceBadges.get(opt.index());
            String displayText = (badge != null && !badge.isBlank()) ? badge + " " + opt.text() : opt.text();
            TextButton btn = new TextButton(displayText, () -> {
                if (opt.enabled()) {
                    if (choiceHistoryStore != null) {
                        UiPolishAndServices.ChoiceHistoryTracker.recordChoice(
                                choiceHistoryStore, currentHistoryLabel, opt.text());
                    }
                    choiceListener.accept(prompt.options().stream().filter(ScriptRuntime.ChoiceOption::visible)
                            .map(ScriptRuntime.ChoiceOption::text).toList(), opt.text());
                    session.choose(opt.index());
                    syncFromRuntime(true);
                }
            });
            float width = 850.0f * choiceWidthScale();
            btn.setPreferredSize(width, 54.0f);
            // Lange Listen (>= 4) laufen im Querformat zweispaltig; Hochformat (#1846) immer einspaltig.
            boolean twoColumns = visibleCount >= LONG_LIST_THRESHOLD;
            btn.setResponsiveRules(List.of(
                    UiResponsive.Rule.media("(orientation: landscape)",
                            Map.of("width", twoColumns ? "48%" : String.valueOf(Math.round(width)))),
                    UiResponsive.Rule.media("(orientation: portrait)", Map.of("width", "100%"))));
            btn.setEnabled(opt.enabled());
            boolean previouslyPicked = choiceHistoryStore != null
                    && UiPolishAndServices.ChoiceHistoryTracker.wasPreviouslyChosen(
                            choiceHistoryStore, currentHistoryLabel, opt.text());
            if (!opt.enabled()) {
                btn.setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
                btn.setBorderColorHex(ThemePalette.BORDER);
                String reason = disabledReasons.get(opt.index());
                if (reason != null && !reason.isBlank()) {
                    btn.setTooltipText(reason);
                }
                btn.setAlpha(0.55f);
            } else {
                btn.setBackgroundColorHex(previouslyPicked ? ThemePalette.PANEL_SURFACE : ThemePalette.ELEVATED);
                btn.setBorderColorHex(ThemePalette.ACCENT_IDLE);
            }
            btn.setBorderThickness(1.5f);
            btn.setCornerRadius(8.0f);
            if (statPreviews.containsKey(opt.index())) {
                btn.addChild(new ChoiceStatPreviewBadge(statPreviews.get(opt.index()), statHintPreferences));
            }
            optionButtons.add(btn);
            optionsContainer.addChild(btn);
        }
        fitHeights();
    }

    /**
     * Schriften, mit denen die Karte gezeichnet wird; ihre Größe bestimmt die Höhe der Optionen ({@code #2701}).
     *
     * @param fontManager Schriften
     */
    public void setFontManager(FontManager fontManager) {
        this.fontManager = fontManager;
        syncFromRuntime(true);
    }

    private String metricsKey() {
        return fontManager == null ? "" : fontManager.getGlobalTextScale() + "|"
                + fontManager.isDyslexiaFriendlyMode() + "|" + fontManager.getDefaultFontPath();
    }

    private void fitHeights() {
        fittedFor = metricsKey();
        float width = 850.0f * choiceWidthScale();
        boolean twoColumns = optionButtons.size() >= LONG_LIST_THRESHOLD;
        float content = 0.0f;
        float rowHeight = 0.0f;
        for (int i = 0; i < optionButtons.size(); i++) {
            TextButton button = optionButtons.get(i);
            float column = twoColumns ? width * 0.48f : width;
            float wrap = Math.max(1.0f, column - button.getPaddingLeft() - button.getPaddingRight());
            float text = StyledTextLayout.layout(TextTagParser.parse(button.getText()),
                    UiRenderSupport.resolveFontManager(fontManager), wrap, button.getFontSize(), 1.1f,
                    ThemePalette.TEXT_PRIMARY, false).getTotalHeight();
            float height = Math.max(54.0f, (float) Math.ceil(text) + button.getPaddingTop()
                    + button.getPaddingBottom() + 8.0f);
            button.setPreferredSize(width, height);
            rowHeight = Math.max(rowHeight, height);
            if (!twoColumns || i % 2 == 1 || i == optionButtons.size() - 1) {
                content += rowHeight + (content > 0.0f ? 12.0f : 0.0f);
                rowHeight = 0.0f;
            }
        }
        float chrome = cardFrame.getPaddingTop() + cardFrame.getPaddingBottom()
                + (captionLabel.isVisible() ? 50.0f : 0.0f) + (timeoutBar.isVisible() ? 26.0f : 0.0f);
        float visible = Math.min(content, MAX_CARD_HEIGHT - chrome);
        optionsContainer.setPreferredSize(width, content);
        optionsViewport.setPreferredSize(width, visible);
        optionsViewport.setScrollY(0.0f);
        cardFrame.setPreferredSize(900.0f * choiceWidthScale(), Math.max(520.0f, visible + chrome));
    }

    Viewport optionsViewport() {
        return optionsViewport;
    }

    /**
     * Hinterlegt die angekündigten Wirkungen einer Option ({@code #1900}).
     *
     * @param optionIndex 0-basierter Optionsindex
     * @param effects     Wirkungen, leer entfernt den Hinweis
     */
    public void setStatPreview(int optionIndex, List<ChoiceStatPreviewBadge.Effect> effects) {
        if (effects == null || effects.isEmpty()) {
            statPreviews.remove(optionIndex);
        } else {
            statPreviews.put(optionIndex, List.copyOf(effects));
        }
        if (lastPrompt != null) {
            syncFromRuntime(true);
        }
    }

    /**
     * Koppelt die Hinweise an die Spoiler-Einstellung ({@code #1900}).
     *
     * @param preferences Einstellungen
     */
    public void bindStatHintPreference(PreferencesState preferences) {
        this.statHintPreferences = Objects.requireNonNull(preferences, "preferences");
    }

    @Override
    public void layout(float logicalWidth, float logicalHeight) {
        super.layout(logicalWidth, logicalHeight);
        for (TextButton button : optionButtons) {
            Rect2f b = button.getBounds();
            for (UiNode child : button.getChildren()) {
                child.layout(new Rect2f(b.x() + 12.0f, b.y() + 4.0f, b.width() - 24.0f, 20.0f));
            }
        }
    }

    /**
     * Returns an unmodifiable list of currently rendered visible choice buttons.
     *
     * @return visible option buttons
     */
    public List<TextButton> getOptionButtons() {
        return Collections.unmodifiableList(optionButtons);
    }

    /**
     * Returns the countdown timer progress bar widget.
     *
     * @return timeout bar widget
     */
    public Bar getTimeoutBar() {
        return timeoutBar;
    }

    /**
     * Returns the optional menu caption label widget.
     *
     * @return caption label
     */
    public TextWidget getCaptionLabel() {
        return captionLabel;
    }

    /**
     * Enables or disables {@code 1..9} numeric hotkeys for selecting visible options ({@code #0406}).
     *
     * @param enabled {@code true} to allow numeric choice shortcuts
     */
    public void setNumericHotkeysEnabled(boolean enabled) {
        this.numericHotkeysEnabled = enabled;
    }

    /**
     * Returns whether numeric choice hotkeys are enabled.
     *
     * @return {@code true} if enabled
     */
    public boolean isNumericHotkeysEnabled() {
        return numericHotkeysEnabled;
    }

    /**
     * Attempts to activate option {@code digit1To9} (1-based) via numeric hotkey ({@code #0406}).
     *
     * @param digit1To9 key digit in {@code [1..9]}
     * @return {@code true} if a matching enabled option was triggered
     */
    public boolean handleNumericHotkey(int digit1To9) {
        if (!numericHotkeysEnabled || digit1To9 < 1 || digit1To9 > 9) {
            return false;
        }
        int idx = digit1To9 - 1;
        if (idx >= optionButtons.size()) {
            return false;
        }
        TextButton btn = optionButtons.get(idx);
        if (!btn.isEnabled()) {
            return false;
        }
        btn.click();
        return true;
    }

    /**
     * Configures an explanatory tooltip displayed on a disabled choice option ({@code #0390}).
     *
     * @param optionIndex original 0-based choice option index
     * @param reason      human-readable lock explanation (e.g., {@code "Requires Courage >= 20"})
     */
    public void setDisabledReason(int optionIndex, String reason) {
        if (reason == null || reason.isBlank()) {
            disabledReasons.remove(optionIndex);
        } else {
            disabledReasons.put(optionIndex, reason.trim());
        }
    }

    /**
     * Configures an optional prefix badge icon/label next to a choice option ({@code #0405}).
     *
     * @param optionIndex original 0-based choice option index
     * @param badge       badge token (e.g., {@code "[♥]"} or {@code "[★]"})
     */
    public void setChoiceBadge(int optionIndex, String badge) {
        if (badge == null || badge.isBlank()) {
            choiceBadges.remove(optionIndex);
        } else {
            choiceBadges.put(optionIndex, badge.trim());
        }
    }

    /**
     * Meldet jede getroffene Wahl vor dem Fortsetzen ({@code #1991}).
     *
     * @param listener Antworten des Menüs und die gewählte
     */
    void setChoiceListener(java.util.function.BiConsumer<java.util.List<String>, String> listener) {
        this.choiceListener = listener;
    }

    /**
     * Binds persistent choice history tracking for visual marking of previously chosen options ({@code #0422}).
     *
     * @param persistent  persistent storage
     * @param labelScope  logical menu scope label
     */
    public void bindChoiceHistory(PersistentAccess persistent, String labelScope) {
        this.choiceHistoryStore = persistent;
        this.currentHistoryLabel = labelScope != null ? labelScope : "";
    }

    /** Breitenfaktor der Auswahlknöpfe für die aktive Sprache aus {@code choiceWidthScale[.sprache]} (#2799). */
    private float choiceWidthScale() {
        var config = session.getRuntime().getProjectAst().configValues();
        String value = config.getOrDefault("choiceWidthScale." + session.getPreferencesState().getLanguage(),
                config.getOrDefault("choiceWidthScale", "1"));
        try {
            return Math.clamp(Float.parseFloat(value.replace("\"", "").trim()), 0.5f, 2.0f);
        } catch (NumberFormatException ex) {
            return 1.0f;
        }
    }
}
