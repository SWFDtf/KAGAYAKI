package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.TextToSpeechService;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.core.PortraitLayout;
import de.swfdtf.core.SafeAreaProvider;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.Romanizer;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Classic ADV bottom-panel dialogue presentation screen ({@code Z = 200}).
 *
 * <p>Features the canonical {@code (140, 790, 1640, 250)} dialogue box, elevated speaker badge,
 * {@link PreferencesState#getTextSpeedCps()}-synced typewriter reveal, throttled character voice
 * bleeps, Auto-Forward timer, Skip mode respecting {@code skipUnread} and {@code skipAfterChoices},
 * self-voicing TTS integration, and an embedded QuickMenu action row.</p>
 */
public class AdvDialogueScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "adv_dialogue";

    /** vJava-Variable für die Zweitleiste im Dialogkasten; {@code $ textbox_quick_menu = true} zeigt sie. */
    public static final String TEXTBOX_QUICK_MENU_VARIABLE = "textbox_quick_menu";

    /** Logical X coordinate of the bottom ADV dialogue box. */
    public static final float PANEL_X = 140.0f;

    /** Logical Y coordinate of the bottom ADV dialogue box. */
    public static final float PANEL_Y = 790.0f;

    /** Logical width of the bottom ADV dialogue box. */
    public static final float PANEL_W = 1640.0f;

    /** Logical height of the bottom ADV dialogue box. */
    public static final float PANEL_H = 250.0f;

    /** Minimum time in seconds between consecutive procedural voice bleeps. */
    public static final double BLEEP_THROTTLE_SECONDS = 0.055;

    /** Step interval in seconds while fast-skipping dialogue lines. */
    public static final double SKIP_STEP_SECONDS = 0.05;

    /** Höhe, um die das Sprecher-Badge über die Textbox hinausragt. */
    private Supplier<List<InlineGlossaryLink.Term>> glossary = List::of;
    private static final float SPEAKER_RISE = 42.0f;

    private final ScriptSession session;
    private final ScreenManager screenManager;
    private AudioEngine explicitAudioEngine;
    private TextToSpeechService explicitTtsService;

    private final Fixed rootContainer;
    private final Frame dialoguePanel;
    private final Frame sidePortraitNode;
    private final Frame speakerBox;
    private final TextWidget speakerText;
    private final TextWidget dialogueText;
    private final TextWidget secondText;
    private float secondHeight;
    private final TextWidget statusBadge;
    private final HBox quickMenuRow;
    private final TextButton skipButton;
    private final TextButton autoButton;

    private Rect2f panelBounds = new Rect2f(PANEL_X, PANEL_Y, PANEL_W, PANEL_H);
    private String sidePortraitAssetPath;
    private ScreenOrientation orientation = ScreenOrientation.LANDSCAPE;
    private ScriptRuntime.DialoguePrompt lastPrompt;
    private StyledTextLayout.TypewriterController fallbackTypewriter;
    private int lastObservedVisibleChars = 0;
    private double bleepCooldown = 0.0;
    private int bleepCount = 0;

    private boolean skipActive = false;
    private boolean skipToChoiceActive = false;
    private boolean skipToNewChoice = false;
    private boolean autoActive = false;
    private boolean autoSuspended = false;
    private double autoTimer = 0.0;
    private double skipTimer = 0.0;

    /**
     * Creates an {@code AdvDialogueScreen} bound to {@code session} and {@code screenManager}.
     *
     * @param session       active script session
     * @param screenManager UI screen manager for opening modal screens
     */
    public AdvDialogueScreen(ScriptSession session, ScreenManager screenManager) {
        this(session, screenManager, null, null);
    }

    /**
     * Creates an {@code AdvDialogueScreen} with explicit audio/TTS dependencies (useful for testing).
     *
     * @param session       active script session
     * @param screenManager UI screen manager
     * @param audioEngine   optional audio engine override
     * @param ttsService    optional TTS service override
     */
    public AdvDialogueScreen(
            ScriptSession session,
            ScreenManager screenManager,
            AudioEngine audioEngine,
            TextToSpeechService ttsService
    ) {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS, false);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.screenManager = screenManager;
        this.explicitAudioEngine = audioEngine;
        this.explicitTtsService = ttsService;

        this.rootContainer = new Fixed();

        this.dialoguePanel = new Frame() {
            @Override
            protected boolean onMouseDown(float lx, float ly, int button) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    if (tryHandleDialogueLinkClick(lx, ly)) {
                        return true;
                    }
                    handlePrimaryAdvance();
                    return true;
                }
                return false;
            }
        };
        this.dialoguePanel.setBackgroundColorHex(ThemePalette.PANEL_GLASS)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(1.5f)
                .setCornerRadius(10.0f)
                .setPadding(24.0f);

        this.sidePortraitNode = new Frame() {
            @Override
            protected void renderSelf(
                    RenderPipeline2D pipeline,
                    FontManager fontManager,
                    TextureManager textureManager,
                    double elapsedSeconds
            ) {
                if (sidePortraitAssetPath != null && !sidePortraitAssetPath.isBlank()) {
                    UiRenderSupport.drawTexture(
                            pipeline, textureManager, sidePortraitAssetPath,
                            getContentBounds(), null, getAlpha()
                    );
                }
            }
        };
        this.sidePortraitNode.setId("speaker_side_portrait");
        this.sidePortraitNode.setBackgroundColorHex(ThemePalette.ELEVATED)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(1.0f)
                .setCornerRadius(6.0f)
                .setPadding(4.0f);
        this.sidePortraitNode.setVisible(false);

        this.speakerBox = new Frame();
        this.speakerBox.setBackgroundColorHex(ThemePalette.ELEVATED)
                .setBorderColorHex(ThemePalette.ACCENT_IDLE)
                .setBorderThickness(1.5f)
                .setCornerRadius(8.0f)
                .setPadding(16.0f, 8.0f);

        this.speakerText = new TextWidget("");
        this.speakerText.setFontSize(26.0f);
        this.speakerText.setColorHex(ThemePalette.ACCENT_HOVER);
        this.speakerText.setDropShadow(true);
        this.speakerBox.addChild(this.speakerText);

        this.dialogueText = new TextWidget("");
        this.dialogueText.setFontSize(28.0f);
        this.dialogueText.setColorHex(ThemePalette.TEXT_PRIMARY);
        this.dialogueText.setDropShadow(true);

        this.secondText = new TextWidget("");
        this.secondText.setDropShadow(true);

        this.statusBadge = new TextWidget("");
        this.statusBadge.setFontSize(18.0f);
        this.statusBadge.setColorHex(ThemePalette.ACTIVE_SELECTED);
        this.statusBadge.setDropShadow(true);

        this.quickMenuRow = new HBox();
        this.quickMenuRow.setSpacing(8.0f);
        this.quickMenuRow.setAlignCenterY(true);

        TextButton rollbackBtn = createQuickButton("Rollback", () -> session.rollback());
        TextButton historyBtn = createQuickButton("History", () -> showScreen(HistoryLogScreen.SCREEN_NAME));
        this.skipButton = createQuickButton("Skip", this::toggleSkip);
        this.autoButton = createQuickButton("Auto", this::toggleAuto);
        TextButton qSaveBtn = createQuickButton("Q.Save", this::performQuickSave);
        TextButton qLoadBtn = createQuickButton("Q.Load", this::performQuickLoad);
        TextButton prefsBtn = createQuickButton("Prefs", () -> showScreen(PreferencesScreen.SCREEN_NAME));

        this.quickMenuRow.addChild(rollbackBtn);
        this.quickMenuRow.addChild(historyBtn);
        this.quickMenuRow.addChild(this.skipButton);
        this.quickMenuRow.addChild(this.autoButton);
        this.quickMenuRow.addChild(qSaveBtn);
        this.quickMenuRow.addChild(qLoadBtn);
        this.quickMenuRow.addChild(prefsBtn);
        // Die untere Leiste (QuickMenuScreen) zeigt dieselben Funktionen; im Kasten nur auf Wunsch.
        this.quickMenuRow.setVisible(false);

        placePanel(PANEL_X, PANEL_Y, PANEL_W, PANEL_H);

        setRoot(this.rootContainer);
        registerDefaultBindings();
    }

    private boolean voiceFallsBack(ScriptRuntime runtime, String voicePath) {
        return de.swfdtf.audio.AudioRuntimeServices.LocalizedVoiceResolver.resolveDub(
                runtime.getProjectAst().projectRoot(), voicePath, session.getLocalizationManager().getCurrentLanguage(),
                runtime.getProjectAst().configValues().get("voiceLanguage")).fallback();
    }

    /** {@code config textReveal = ink|stamp|sparks} ({@code #2781}); Reduced Motion schaltet die Effekte ab. */
    private StyledTextLayout.RevealEffect revealEffect(ScriptRuntime runtime) {
        String value = runtime.getProjectAst().configValues().get("textReveal");
        if (value == null || prefs().isReduceMotion()) {
            return StyledTextLayout.RevealEffect.NONE;
        }
        return java.util.Arrays.stream(StyledTextLayout.RevealEffect.values())
                .filter(effect -> effect.name().equalsIgnoreCase(value.trim())).findFirst()
                .orElse(StyledTextLayout.RevealEffect.NONE);
    }

    private PreferencesState prefs() {
        return session.getPreferencesState();
    }

    // Zweitzeile (#2080): nur zeigen, wenn eingeschaltet und wirklich eine andere Fassung vorliegt.
    private void showSecondSubtitle(ScriptRuntime runtime, ScriptRuntime.DialoguePrompt prompt, String primary) {
        PreferencesState prefs = prefs();
        String language = prefs.getSecondSubtitleLanguage();
        String text = prompt == null || language.isEmpty() ? ""
                : "romaji".equals(language) ? Romanizer.romanize(primary) : runtime.dialogueTextIn(language, prompt);
        if (text.equals(primary)) {
            text = "";
        }
        secondText.setText(text);
        secondText.setFontSize(prefs.getSecondSubtitleSize());
        secondText.setColorHex(prefs.getSecondSubtitleColor());
        float height = text.isEmpty() ? 0 : prefs.getSecondSubtitleSize() * 2.8f;
        if (height != secondHeight || !text.isEmpty()) {
            secondHeight = height;
            placePanel(panelBounds.x(), panelBounds.y(), panelBounds.width(), panelBounds.height());
        }
    }

    /**
     * The second subtitle line.
     *
     * @return widget, empty text while off
     */
    public TextWidget getSecondSubtitleText() {
        return secondText;
    }

    private void placePanel(float x, float y, float w, float h) {
        this.panelBounds = new Rect2f(x, y, w, h);
        this.rootContainer.clearChildren();
        // Die Zweitzeile vergrößert den Kasten nach oben, die Hauptzeile behält ihren Platz.
        y -= secondHeight;
        h += secondHeight;
        this.rootContainer.addChildAt(this.dialoguePanel, x, y, w, h);
        this.rootContainer.addChildAt(this.sidePortraitNode, x + 18.0f, y + 26.0f, 110.0f, 140.0f);
        this.rootContainer.addChildAt(this.speakerBox, x + 24.0f, y - SPEAKER_RISE, 340.0f, 50.0f);
        float textHeight = Math.max(152.0f, h - 98.0f);
        boolean above = prefs().isSecondSubtitleAbove();
        textHeight -= secondHeight;
        this.rootContainer.addChildAt(this.dialogueText, x + 144.0f, y + 42.0f + (above ? secondHeight : 0),
                w - 180.0f, textHeight);
        if (secondHeight > 0) {
            this.rootContainer.addChildAt(this.secondText, x + 144.0f, y + 42.0f + (above ? 0 : textHeight),
                    w - 180.0f, secondHeight);
        }
        this.rootContainer.addChildAt(this.statusBadge, x + w - 240.0f, y + 12.0f, 210.0f, 28.0f);
        this.rootContainer.addChildAt(this.quickMenuRow, x + w - 770.0f, y + h - 50.0f, 740.0f, 36.0f);
    }

    /**
     * Richtet Textbox, Sprecher-Badge und QuickMenu am sicheren Bereich des Geräts aus ({@code #5444}): Der Block aus
     * Badge und Panel wird minimal in {@link SafeAreaProvider#safeRectLogical()} verschoben (bzw. verkleinert).
     * Wird automatisch in {@link #onShow()} angewendet, wenn ein {@link SafeAreaProvider} als Service registriert ist.
     *
     * @param provider Safe-Area-Anbieter ({@code null} stellt das kanonische Layout wieder her)
     */
    public void applySafeArea(SafeAreaProvider provider) {
        if (provider == null) {
            placePanel(PANEL_X, PANEL_Y, PANEL_W, PANEL_H);
            return;
        }
        Rect2f block = provider.fit(new Rect2f(PANEL_X, PANEL_Y - SPEAKER_RISE, PANEL_W, PANEL_H + SPEAKER_RISE));
        placePanel(block.x(), block.y() + SPEAKER_RISE, block.width(), block.height() - SPEAKER_RISE);
    }

    /**
     * Setzt die Textbox für die Ausrichtung ({@code #5592}); Text, Schreibmaschinenstand und Skip/Auto bleiben.
     *
     * @param target   Ausrichtung
     * @param portrait Hochformat-Geometrie (nur bei {@link ScreenOrientation#PORTRAIT} benutzt)
     */
    public void applyOrientation(ScreenOrientation target, PortraitLayout portrait) {
        this.orientation = Objects.requireNonNull(target, "target");
        if (target == ScreenOrientation.PORTRAIT) {
            Rect2f box = portrait.textbox();
            placePanel(box.x(), box.y(), box.width(), box.height());
        } else {
            applySafeArea(session.getEngineApi().getService(SafeAreaProvider.class));
        }
    }

    /**
     * Liefert das logische Rechteck des Sprecher-Badges oberhalb der Textbox.
     *
     * @return Badge-Rechteck in logischen Koordinaten
     */
    public Rect2f getSpeakerBadgeBounds() {
        return new Rect2f(panelBounds.x() + 24.0f, panelBounds.y() - SPEAKER_RISE, 340.0f, 50.0f);
    }

    private void registerDefaultBindings() {
        addKeyBinding(GLFW.GLFW_KEY_SPACE, this::handlePrimaryAdvance);
        addKeyBinding(GLFW.GLFW_KEY_ENTER, this::handlePrimaryAdvance);
        addKeyBinding(GLFW.GLFW_KEY_KP_ENTER, this::handlePrimaryAdvance);
        addKeyBinding(GLFW.GLFW_KEY_A, this::toggleAuto);
        addKeyBinding(GLFW.GLFW_KEY_S, this::performQuickSave);
        addKeyBinding(GLFW.GLFW_KEY_L, this::performQuickLoad);
        addKeyBinding(GLFW.GLFW_KEY_H, () -> showScreen(HistoryLogScreen.SCREEN_NAME));
        addKeyBinding(GLFW.GLFW_KEY_G, this::openFirstGlossaryLink);
        addKeyBinding(GLFW.GLFW_KEY_N, this::startSkipToNewChoice);
        addKeyBinding(GLFW.GLFW_KEY_V, this::toggleSelfVoicing);
        addKeyBinding(GLFW.GLFW_KEY_PAGE_UP, () -> session.rollback());
        addKeyBinding(GLFW.GLFW_KEY_PAGE_DOWN, () -> session.rollForward());
    }

    private static TextButton createQuickButton(String label, Runnable action) {
        TextButton btn = new TextButton(label, action);
        btn.setPreferredSize(98.0f, 34.0f);
        btn.setBackgroundColorHex(ThemePalette.ELEVATED);
        btn.setBorderColorHex(ThemePalette.BORDER);
        btn.setBorderThickness(1.0f);
        btn.setCornerRadius(6.0f);
        return btn;
    }

    @Override
    public void onShow() {
        SafeAreaProvider safeArea = session.getEngineApi().getService(SafeAreaProvider.class);
        if (safeArea != null && orientation == ScreenOrientation.LANDSCAPE) {
            applySafeArea(safeArea);
        }
        syncFromRuntime(true);
        applyHighContrastStyling();
        updateStatusIndicators();
    }

    @Override
    public boolean triggerKeyBindings(int key, int mods) {
        KeybindingRemapper remapper = session.getEngineApi().getService(KeybindingRemapper.class);
        if (remapper == null) {
            return super.triggerKeyBindings(key, mods);
        }
        if ((mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0) {
            return false;
        }
        String action = remapper.findActionForKey(key).orElse(null);
        if ("Advance".equals(action)) {
            handlePrimaryAdvance();
            return true;
        }
        if ("QuickSave".equals(action)) {
            performQuickSave();
            return true;
        }
        if ("QuickLoad".equals(action)) {
            performQuickLoad();
            return true;
        }
        if ("Rollback".equals(action)) {
            session.rollback();
            return true;
        }
        if ("RollForward".equals(action)) {
            session.rollForward();
            return true;
        }
        return false;
    }

    @Override
    public void update(double dt) {
        if (!isVisible()) {
            return;
        }
        ScriptRuntime runtime = session.getRuntime();
        PreferencesState prefs = session.getPreferencesState();

        if (skipToNewChoice && session.passSeenMenu()) {
            skipToChoiceActive = true;
        }
        if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU
                || runtime.getStatus() == ScriptRuntime.Status.ENDED) {
            skipToNewChoice = false;
            skipToChoiceActive = false;
            if (!prefs.isSkipAfterChoices()) {
                skipActive = false;
            }
        }

        syncFromRuntime(false);
        applyHighContrastStyling();

        if (bleepCooldown > 0.0) {
            bleepCooldown = Math.max(0.0, bleepCooldown - dt);
        }

        StyledTextLayout.TypewriterController activeTw = resolveActiveTypewriter();
        int beforeChars = activeTw != null ? activeTw.getVisibleCharCount() : lastObservedVisibleChars;

        boolean hasWidgetTw = dialogueText.getTypewriter() != null;
        super.update(dt);
        if (!hasWidgetTw && fallbackTypewriter != null && dt >= 0.0) {
            fallbackTypewriter.advance(dt);
        }

        activeTw = resolveActiveTypewriter();
        int afterChars = activeTw != null ? activeTw.getVisibleCharCount() : beforeChars;
        if (afterChars > lastObservedVisibleChars) {
            triggerVoiceBleepForNewChars(lastObservedVisibleChars, afterChars);
            lastObservedVisibleChars = afterChars;
        }

        if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE && lastPrompt != null) {
            handleSkipAndAuto(dt, runtime, prefs, activeTw);
        }
        updateStatusIndicators();
    }

    private void handleSkipAndAuto(
            double dt,
            ScriptRuntime runtime,
            PreferencesState prefs,
            StyledTextLayout.TypewriterController tw
    ) {
        if (skipToChoiceActive) {
            skipTimer += dt;
            if (skipTimer >= SKIP_STEP_SECONDS) {
                skipTimer = 0.0;
                revealAllImmediate(tw);
                session.advance();
                syncFromRuntime(false);
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU
                        || runtime.getStatus() == ScriptRuntime.Status.ENDED) {
                    skipToChoiceActive = false;
                }
            }
            return;
        }

        if (skipActive) {
            if (!canSkipPrompt(lastPrompt, prefs)) {
                skipActive = false;
                skipTimer = 0.0;
                return;
            }
            skipTimer += dt;
            if (skipTimer >= SKIP_STEP_SECONDS) {
                skipTimer = 0.0;
                revealAllImmediate(tw);
                session.advance();
                syncFromRuntime(false);
            }
            return;
        }

        if (autoActive && !autoSuspended) {
            boolean finished = tw == null || tw.isFinished();
            if (finished) {
                autoTimer += dt;
                if (autoTimer >= prefs.getAutoForwardDelaySeconds()) {
                    autoTimer = 0.0;
                    session.advance();
                    syncFromRuntime(false);
                }
            }
        }
    }

    /**
     * Advances the typewriter reveal to the next wait/end, or advances the script if finished.
     */
    public void handlePrimaryAdvance() {
        ScriptRuntime runtime = session.getRuntime();
        if (runtime.getStatus() != ScriptRuntime.Status.WAITING_DIALOGUE) {
            session.advance();
            syncFromRuntime(false);
            return;
        }
        StyledTextLayout.TypewriterController tw = resolveActiveTypewriter();
        if (tw != null && !tw.isFinished()) {
            tw.clickOrAdvance();
            lastObservedVisibleChars = tw.getVisibleCharCount();
            return;
        }
        autoTimer = 0.0;
        session.advance();
        syncFromRuntime(false);
    }

    /**
     * Toggles skip mode.
     *
     * @return new skip state
     */
    public boolean toggleSkip() {
        setSkipActive(!skipActive);
        return skipActive;
    }

    /**
     * Sets skip mode active or inactive.
     *
     * @param active desired skip state
     */
    public void setSkipActive(boolean active) {
        this.skipActive = active;
        this.skipTimer = 0.0;
        if (active) {
            this.autoActive = false;
            this.autoTimer = 0.0;
        }
        updateStatusIndicators();
    }

    /**
     * Toggles auto-advance mode.
     *
     * @return new auto-advance state
     */
    public boolean toggleAuto() {
        setAutoActive(!autoActive);
        return autoActive;
    }

    /**
     * Sets auto-advance mode active or inactive.
     *
     * @param active desired auto-advance state
     */
    public void setAutoActive(boolean active) {
        this.autoActive = active;
        this.autoTimer = 0.0;
        if (active) {
            this.skipActive = false;
            this.skipTimer = 0.0;
        }
        updateStatusIndicators();
    }

    /**
     * Hält den Auto-Modus an, ohne ihn auszuschalten (z. B. bei offenem Plattform-Overlay, {@code #5497}).
     *
     * @param suspended {@code true} zum Anhalten
     */
    public void setAutoSuspended(boolean suspended) {
        this.autoSuspended = suspended;
    }

    /**
     * Returns whether skip mode is currently active.
     *
     * @return {@code true} if skip mode is currently active
     */
    public boolean isSkipActive() {
        return skipActive;
    }

    /**
     * Like {@link #startSkipToNextChoice()}, but passes menus whose options have all been chosen before
     * ({@code #2264}). Key {@code N}.
     */
    public void startSkipToNewChoice() {
        startSkipToNextChoice();
        this.skipToNewChoice = true;
    }

    /**
     * Activates skip-to-next-choice fast-forward mode regardless of {@code skipUnread} until a
     * menu choice ({@code WAITING_MENU}) or script end is reached.
     */
    public void startSkipToNextChoice() {
        this.skipToNewChoice = false;
        this.skipToChoiceActive = true;
        this.skipActive = false;
        this.autoActive = false;
        this.skipTimer = 0.0;
        this.autoTimer = 0.0;
        updateStatusIndicators();
    }

    /**
     * Returns whether skip-to-next-choice mode is currently active.
     *
     * @return {@code true} if skipping to next choice
     */
    public boolean isSkipToChoiceActive() {
        return skipToChoiceActive;
    }

    /**
     * Begriffe, die im Dialog zu Codex-Links werden ({@code #2754}).
     *
     * @param terms Begriffe der aktiven Sprache, je Zeile neu abgefragt
     */
    public void setGlossary(Supplier<List<InlineGlossaryLink.Term>> terms) {
        this.glossary = Objects.requireNonNull(terms, "terms");
    }

    /** Öffnet den ersten Glossar-Link der Zeile (Taste G). */
    private void openFirstGlossaryLink() {
        StyledTextLayout layout = dialogueText.getLayout();
        if (layout == null) {
            return;
        }
        layout.getHyperlinkHitboxes().stream()
                .map(StyledTextLayout.HyperlinkHitbox::actionTarget)
                .filter(target -> target != null && target.startsWith("codex:"))
                .findFirst()
                .ifPresent(target -> openCodex(target.substring("codex:".length()).trim()));
    }

    private void openCodex(String entryId) {
        if (screenManager == null) {
            return;
        }
        if (screenManager.getScreen(CodexScreen.SCREEN_NAME) instanceof CodexScreen codex) {
            codex.openEntry(entryId);
        }
        screenManager.showScreen(CodexScreen.SCREEN_NAME);
    }

    /**
     * Returns the speaker side-image portrait node.
     *
     * @return side portrait {@link UiNode}
     */
    public UiNode getSidePortraitNode() {
        return sidePortraitNode;
    }

    private boolean tryHandleDialogueLinkClick(float lx, float ly) {
        StyledTextLayout layout = dialogueText.getLayout();
        if (layout == null || layout.getHyperlinkHitboxes().isEmpty()) {
            return false;
        }
        Rect2f textInner = dialogueText.getContentBounds();
        float localX = lx - textInner.x();
        float localY = ly - textInner.y();
        for (StyledTextLayout.HyperlinkHitbox hitbox : layout.getHyperlinkHitboxes()) {
            if (hitbox.bounds().contains(localX, localY)) {
                String target = hitbox.actionTarget();
                if (target != null && target.startsWith("codex:") && screenManager != null) {
                    openCodex(target.substring("codex:".length()).trim());
                    return true;
                }
                if (target != null && target.startsWith("jump:")) {
                    session.getRuntime().jumpToLabel(target.substring("jump:".length()).trim());
                    return true;
                }
                if (target != null && target.startsWith("screen:") && screenManager != null) {
                    screenManager.showScreen(target.substring("screen:".length()).trim());
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns whether auto-advance mode is currently active.
     *
     * @return {@code true} if auto-advance mode is currently active
     */
    public boolean isAutoActive() {
        return autoActive;
    }

    /**
     * Returns the number of voice bleeps triggered so far.
     *
     * @return number of voice bleeps triggered so far
     */
    public int getBleepCount() {
        return bleepCount;
    }

    /**
     * Returns the current typewriter visible character count.
     *
     * @return current typewriter visible character count
     */
    public int getVisibleCharCount() {
        StyledTextLayout.TypewriterController tw = resolveActiveTypewriter();
        return tw != null ? tw.getVisibleCharCount() : dialogueText.getText().length();
    }

    /**
     * Returns whether the active line's typewriter reveal has finished.
     *
     * @return {@code true} when the active line's typewriter reveal has finished
     */
    public boolean isTypewriterFinished() {
        StyledTextLayout.TypewriterController tw = resolveActiveTypewriter();
        return tw == null || tw.isFinished();
    }

    /**
     * Returns the current logical bounds of the bottom ADV panel (canonical unless a safe area was applied).
     *
     * @return logical bounds of the bottom ADV panel
     */
    public Rect2f getDialogueBoxBounds() {
        return secondHeight == 0 ? panelBounds : new Rect2f(panelBounds.x(), panelBounds.y() - secondHeight,
                panelBounds.width(), panelBounds.height() + secondHeight);
    }

    /**
     * Returns the speakerNameWidget value.
     *
     * @return the resulting value
     */
    public TextWidget getSpeakerNameWidget() {
        return speakerText;
    }

    /**
     * Returns the dialogueTextWidget value.
     *
     * @return the resulting value
     */
    public TextWidget getDialogueTextWidget() {
        return dialogueText;
    }

    /**
     * Returns the quickMenuRow value.
     *
     * @return the resulting value
     */
    public HBox getQuickMenuRow() {
        return quickMenuRow;
    }

    /**
     * Sets the audioEngine value.
     *
     * @param audioEngine the audioEngine argument
     */
    public void setAudioEngine(AudioEngine audioEngine) {
        this.explicitAudioEngine = audioEngine;
    }

    /**
     * Sets the ttsService value.
     *
     * @param ttsService the ttsService argument
     */
    public void setTtsService(TextToSpeechService ttsService) {
        this.explicitTtsService = ttsService;
    }

    /**
     * Synchronizes speaker badge, dialogue text, typewriter speed, and TTS state from {@link ScriptRuntime}.
     *
     * @param force {@code true} to force refresh even if the active prompt reference is unchanged
     */
    public void syncFromRuntime(boolean force) {
        quickMenuRow.setVisible(session.getStateStore().getBoolean(TEXTBOX_QUICK_MENU_VARIABLE, false));
        ScriptRuntime runtime = session.getRuntime();
        ScriptRuntime.DialoguePrompt prompt = runtime.getActiveDialogue();
        PreferencesState prefs = session.getPreferencesState();

        if (!force && Objects.equals(prompt, lastPrompt)) {
            float targetCps = Math.max(0.0f, prefs.getTextSpeedCps());
            if (Math.abs(dialogueText.getTypewriterCps() - targetCps) > 0.01f) {
                dialogueText.setTypewriterCps(targetCps);
            }
            applyHighContrastStyling();
            return;
        }

        lastPrompt = prompt;
        autoTimer = 0.0;
        if (prompt == null) {
            speakerBox.setVisible(false);
            sidePortraitNode.setVisible(false);
            sidePortraitAssetPath = null;
            speakerText.setText("");
            dialogueText.setText("");
            dialogueText.setVisible(true);
            showSecondSubtitle(runtime, null, "");
            fallbackTypewriter = null;
            lastObservedVisibleChars = 0;
            return;
        }

        String speakerName = prompt.speakerName();
        boolean hasSpeaker = speakerName != null && !speakerName.isBlank();
        speakerBox.setVisible(hasSpeaker);
        speakerText.setText(hasSpeaker ? speakerName : "");
        if (prompt.speakerColorHex() != null && !prompt.speakerColorHex().isBlank()) {
            speakerText.setColorHex(prompt.speakerColorHex());
        } else {
            speakerText.setColorHex(ThemePalette.ACCENT_HOVER);
        }

        VJavaAst.CharacterDef charDef = prompt.speakerId() != null
                ? runtime.getProjectAst().characters().get(prompt.speakerId())
                : null;
        String imageTag = charDef != null ? charDef.imageTag() : null;
        VJavaAst.ImageDef imgDef = imageTag != null ? runtime.getProjectAst().images().get(imageTag) : null;
        // Ein layeredimage ohne gleichnamiges Bild hat keine Datei, die als Porträt taugt.
        boolean layeredOnly = imgDef == null && imageTag != null
                && runtime.getProjectAst().layeredImages().containsKey(imageTag);
        if (imageTag != null && !imageTag.isBlank() && !layeredOnly) {
            sidePortraitAssetPath = imgDef != null ? imgDef.assetPath() : imageTag;
            sidePortraitNode.setVisible(true);
        } else {
            sidePortraitAssetPath = null;
            sidePortraitNode.setVisible(false);
        }

        String lineText = prompt.interpolatedText() != null ? prompt.interpolatedText() : "";
        float cps = prefs.getTextSpeedCps();
        dialogueText.setVertical(prefs.isVerticalTextActive());
        dialogueText.setText(InlineGlossaryLink.apply(lineText, glossary.get()));
        dialogueText.setTypewriterCps(cps);
        dialogueText.setRevealEffect(revealEffect(runtime));
        dialogueText.setStylePreset(de.swfdtf.graphics.TextStylePreset
                .fromConfig(runtime.getProjectAst().configValues(), "dialogue").orElse(null));
        if (prompt.voicePath() != null && !prompt.voicePath().isBlank()
                && runtime.getProjectAst().projectRoot() != null) {
            dialogueText.alignToVoice(de.swfdtf.audio.ForcedAlignment.forVoice(
                    runtime.getProjectAst().projectRoot().resolve(prompt.voicePath())));
        }
        dialogueText.shiftReveal(prefs.getAvOffsetMillis() / 1000.0);
        showSecondSubtitle(runtime, prompt, lineText);
        // #2691: Wer den Text vertonter Zeilen abschaltet, bekommt ihn zurück, sobald der Dub fehlt.
        dialogueText.setVisible(prefs.isVoiceSubtitles() || prompt.voicePath() == null
                || prompt.voicePath().isBlank() || voiceFallsBack(runtime, prompt.voicePath()));

        fallbackTypewriter = new StyledTextLayout.TypewriterController(TextTagParser.parse(lineText), cps);
        StyledTextLayout.TypewriterController tw = resolveActiveTypewriter();
        lastObservedVisibleChars = tw != null ? tw.getVisibleCharCount() : 0;

        if (prefs.isSelfVoicing()) {
            TextToSpeechService tts = resolveTts();
            if (tts != null) {
                tts.setEnabled(true);
                tts.speak(lineText);
            }
        } else if (resolveTts() != null) {
            resolveTts().publish(lineText);
        }
        applyHighContrastStyling();
    }

    private void applyHighContrastStyling() {
        boolean highContrast = session.getPreferencesState().isHighContrastDyslexiaFont();
        speakerText.setDropShadow(!highContrast);
        dialogueText.setDropShadow(!highContrast);
        statusBadge.setDropShadow(!highContrast);
        if (highContrast) {
            speakerText.setColorHex("#ffffff");
            dialogueText.setColorHex(ThemePalette.TEXT_PRIMARY);
            statusBadge.setColorHex("#ffffff");
        } else {
            if (lastPrompt != null && lastPrompt.speakerColorHex() != null
                    && !lastPrompt.speakerColorHex().isBlank()) {
                speakerText.setColorHex(lastPrompt.speakerColorHex());
            } else {
                speakerText.setColorHex(ThemePalette.ACCENT_HOVER);
            }
            dialogueText.setColorHex(ThemePalette.TEXT_PRIMARY);
            statusBadge.setColorHex(ThemePalette.ACTIVE_SELECTED);
        }
    }

    private StyledTextLayout.TypewriterController resolveActiveTypewriter() {
        StyledTextLayout.TypewriterController widgetTw = dialogueText.getTypewriter();
        return widgetTw != null ? widgetTw : fallbackTypewriter;
    }

    private static boolean canSkipPrompt(ScriptRuntime.DialoguePrompt prompt, PreferencesState prefs) {
        return prompt != null && (prompt.alreadyRead() || prefs.isSkipUnread());
    }

    private static void revealAllImmediate(StyledTextLayout.TypewriterController tw) {
        if (tw == null) {
            return;
        }
        int guard = 0;
        while (!tw.isFinished() && guard++ < 64) {
            tw.clickOrAdvance();
        }
    }

    private void triggerVoiceBleepForNewChars(int prevCount, int nextCount) {
        if (lastPrompt == null || bleepCooldown > 0.0) {
            return;
        }
        String plain = dialogueText.getTypewriter() != null
                ? TextTagParser.parse(dialogueText.getText()).plainText()
                : TextTagParser.parse(lastPrompt.interpolatedText()).plainText();
        int end = Math.min(nextCount, plain.length());
        boolean hasSpeakableChar = false;
        for (int i = Math.max(0, prevCount); i < end; i++) {
            if (!Character.isWhitespace(plain.charAt(i))) {
                hasSpeakableChar = true;
                break;
            }
        }
        if (!hasSpeakableChar) {
            return;
        }

        AudioEngine audio = resolveAudioEngine();
        if (audio != null) {
            audio.playVoiceBleep(computeSpeakerBleepHz(lastPrompt.speakerId()));
        }
        bleepCount++;
        bleepCooldown = BLEEP_THROTTLE_SECONDS;
    }

    private static double computeSpeakerBleepHz(String speakerId) {
        if (speakerId == null || speakerId.isBlank()) {
            return 440.0;
        }
        int hash = Math.abs(speakerId.hashCode());
        return 300.0 + (hash % 280);
    }

    private void toggleSelfVoicing() {
        PreferencesState prefs = session.getPreferencesState();
        boolean next = !prefs.isSelfVoicing();
        prefs.setSelfVoicing(next);
        TextToSpeechService tts = resolveTts();
        if (tts != null) {
            tts.setEnabled(next);
            if (next && lastPrompt != null) {
                tts.speak(lastPrompt.interpolatedText());
            } else if (!next) {
                tts.stop();
            }
        }
        updateStatusIndicators();
    }

    private void performQuickSave() {
        try {
            session.quickSave();
        } catch (IOException ex) {
            session.getEngineApi().logError("Quick save failed: " + ex.getMessage(), ex);
        }
    }

    private void performQuickLoad() {
        try {
            session.quickLoad();
            syncFromRuntime(true);
        } catch (IOException ex) {
            session.getEngineApi().logError("Quick load failed: " + ex.getMessage(), ex);
        }
    }

    private void showScreen(String name) {
        if (screenManager != null) {
            screenManager.showScreen(name);
        }
    }

    private void updateStatusIndicators() {
        skipButton.setSelected(skipActive);
        autoButton.setSelected(autoActive);
        String badge = "";
        if (skipActive) {
            badge = "SKIP >>";
        } else if (autoActive) {
            badge = "AUTO >";
        }
        if (session.getPreferencesState().isSelfVoicing()) {
            badge = badge.isEmpty() ? "TTS [V]" : badge + " | TTS";
        }
        statusBadge.setText(badge);
    }

    private AudioEngine resolveAudioEngine() {
        return explicitAudioEngine != null ? explicitAudioEngine : UiMediaSupport.findAudioEngine(session);
    }

    private TextToSpeechService resolveTts() {
        return explicitTtsService != null ? explicitTtsService : UiMediaSupport.findTtsService(session);
    }

    // Ob der Punkt auf der sichtbaren Textbox liegt (dort tippt ein Finger weiter, statt die Buehne zu steuern).
    boolean panelContains(float lx, float ly) {
        return isVisible() && dialoguePanel.isVisible() && dialoguePanel.getBounds().contains(lx, ly);
    }

}
