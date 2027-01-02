package de.swfdtf.ui;

import de.swfdtf.core.GamepadNavigationRouter;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Manages the active stack of UI {@link Screen}s sorted by Z-order, handling modal input
 * blocking, mouse/keyboard/gamepad focus traversal, and rendering.
 */
public final class ScreenManager {

    private int reservedKey = -1;

    /** Internal non-modal overlay screen name used for delayed hover tooltips. */
    public static final String TOOLTIP_OVERLAY_NAME = "_tooltip_overlay";
    static final double TOOLTIP_HOVER_DELAY_SECONDS = 0.4;

    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private static final double STICK_SCROLL_PIXELS_PER_SECOND = 1200.0;

    private boolean gamepadConfirmSuppressed;
    private Set<Integer> consumedKeys = Set.of();
    private Set<String> consumedActions = Set.of();
    private boolean stageOwnsNavigation;
    private boolean stageMenuMode;
    private boolean stageActive;
    private boolean padXWasDown;
    private final GamepadNavigationRouter gamepadRouter = new GamepadNavigationRouter();
    private double frameSeconds;
    private int repeatKey = -1;
    private String repeatChars = "";
    private double repeatHeld;
    private double repeatNext;
    private final Deque<String> breadcrumbStack = new ArrayDeque<>();
    private final Deque<UiNode> focusRestoreStack = new ArrayDeque<>();
    private float logicalWidth = RenderPipeline2D.DEFAULT_LOGICAL_WIDTH;
    private float logicalHeight = RenderPipeline2D.DEFAULT_LOGICAL_HEIGHT;
    private final boolean[] previousButtons = new boolean[InputManager.MOUSE_BUTTON_COUNT];
    private final boolean[] previousTrackedKeys = new boolean[512];
    private final boolean[] widgetSuppressedKeys = new boolean[512];
    private MotionSensitivityMatrix motionMatrix;
    private OneHandedAccessibilityMode oneHandedMode;
    private UiNode focusedNode;
    private Consumer<String> focusNarrator;
    private Consumer<UiPolishAndServices.UiCue> soundCueListener;
    private HapticUiBoundaryFeedback haptics;
    private SpatialUiAudioCueEngine uiAudio;
    private float originX;
    private float originY;
    private final List<IntConsumer> keyObservers = new ArrayList<>();
    private UiNode audioHovered;
    private UiLayoutDirection layoutDirection = UiLayoutDirection.LTR;
    private ActionGlyphResolver actionGlyphResolver;

    private final Screen tooltipOverlayScreen;
    private final Fixed tooltipOverlayRoot;
    private final Frame tooltipBox;
    private final TextWidget tooltipLabel;
    private final TooltipLockManager tooltips;
    private boolean lastPressHandled;

    /**
     * Creates an empty {@code ScreenManager}.
     */
    public ScreenManager() {
        this.tooltips = new TooltipLockManager();
        this.tooltipOverlayScreen = new Screen(TOOLTIP_OVERLAY_NAME, 9999, false).keepUnscaled();
        this.tooltipOverlayScreen.setVisible(false);
        this.tooltipOverlayRoot = new Fixed();
        this.tooltipBox = new Frame();
        this.tooltipBox.setBackgroundColorHex(ThemePalette.PANEL_SURFACE)
                .setBorderColorHex(ThemePalette.ACCENT_IDLE)
                .setBorderThickness(1.5f)
                .setCornerRadius(6.0f)
                .setPadding(10.0f, 8.0f);
        this.tooltipLabel = new TextWidget("");
        this.tooltipLabel.setFontSize(18.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        this.tooltipBox.addChild(this.tooltipLabel);
        this.tooltipOverlayRoot.addChildAt(this.tooltipBox, 0.0f, 0.0f, 220.0f, 44.0f);
        this.tooltipOverlayScreen.setRoot(this.tooltipOverlayRoot);
        this.screens.put(TOOLTIP_OVERLAY_NAME, this.tooltipOverlayScreen);
    }

    /**
     * Executes {@code setLogicalSize}.
     *
     * @param width the width argument
     * @param height the height argument
     */
    public void setLogicalSize(float width, float height) {
        this.logicalWidth = Math.max(1.0f, width);
        this.logicalHeight = Math.max(1.0f, height);
    }

    /**
     * Setzt die Layoutrichtung aller Screens ({@code #2634}); wirksam ab dem nächsten Layout-Lauf.
     *
     * @param direction neue Richtung ({@code null} wird als {@link UiLayoutDirection#LTR} behandelt)
     */
    public void setLayoutDirection(UiLayoutDirection direction) {
        this.layoutDirection = direction != null ? direction : UiLayoutDirection.LTR;
    }

    /**
     * Setzt die Layoutrichtung anhand einer Sprachkennung, z. B. {@code ar_SA} ({@code #2634}).
     *
     * @param language Sprach-/Locale-Kennung
     * @see UiLayoutDirection#forLanguage(String)
     */
    public void setLayoutLanguage(String language) {
        setLayoutDirection(UiLayoutDirection.forLanguage(language));
    }

    /**
     * Setzt den Resolver für {@code {action:name}}-Tags in Textwidgets ({@code #2442}); er wertet in jedem
     * {@link #update(double, InputManager)} die Eingabe aus und wird an alle {@link TextWidget}s sichtbarer
     * Screens gebunden, sodass ein Gerätewechsel im selben Frame sichtbar wird.
     *
     * @param resolver Resolver oder {@code null}
     */
    public void setActionGlyphResolver(ActionGlyphResolver resolver) {
        this.actionGlyphResolver = resolver;
    }

    /**
     * Liefert den Prompt-Symbol-Resolver.
     *
     * @return Resolver oder {@code null}
     */
    public ActionGlyphResolver getActionGlyphResolver() {
        return actionGlyphResolver;
    }

    private static void bindActionGlyphs(UiNode node, ActionGlyphResolver resolver) {
        if (node instanceof TextWidget text && text.getActionGlyphResolver() != resolver) {
            text.setActionGlyphResolver(resolver);
        }
        for (UiNode child : node.getChildren()) {
            bindActionGlyphs(child, resolver);
        }
    }

    /**
     * Liefert die aktuelle Layoutrichtung.
     *
     * @return Richtung
     */
    public UiLayoutDirection getLayoutDirection() {
        return layoutDirection;
    }

    private float uiScale = 1.0f;
    private float[] safeInsets = {0.0f, 0.0f, 0.0f, 0.0f};

    /**
     * Skaliert das Layout-Koordinatensystem aller Screens außer den mit {@link Screen#keepUnscaled()} ausgenommenen
     * ({@code #1960}).
     *
     * @param scale Faktor, geklemmt auf {@link GlobalUiScaleSlider#MIN} bis {@link GlobalUiScaleSlider#MAX}
     */
    public void setUiScale(float scale) {
        this.uiScale = Math.clamp(scale, GlobalUiScaleSlider.MIN, GlobalUiScaleSlider.MAX);
        screens.values().forEach(this::applyUiFrame);
    }

    /**
     * Wirksamer UI-Skalierungsfaktor.
     *
     * @return Faktor
     */
    public float getUiScale() {
        return uiScale;
    }

    /**
     * Hält die Oberfläche von den Rändern fern ({@code #1958}).
     *
     * @param left   links in Canvas-Pixeln
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     */
    public void setSafeInsets(float left, float top, float right, float bottom) {
        this.safeInsets = new float[] {left, top, right, bottom};
        screens.values().forEach(this::applyUiFrame);
    }

    private void applyUiFrame(Screen screen) {
        screen.setUiFrame(uiScale, safeInsets[0], safeInsets[1], safeInsets[2], safeInsets[3]);
    }

    /**
     * Executes {@code registerScreen}.
     *
     * @param screen the screen argument
     */
    public void registerScreen(Screen screen) {
        Objects.requireNonNull(screen, "screen must not be null");
        screens.put(screen.getName(), screen);
        applyUiFrame(screen);
    }

    /**
     * Executes {@code showScreen}.
     *
     * @param screen the screen argument
     */
    public void showScreen(Screen screen) {
        Objects.requireNonNull(screen, "screen must not be null");
        screens.put(screen.getName(), screen);
        boolean opensModal = screen.isModal() && !screen.isVisible();
        if (screen.getTransitionDurationSeconds() > 0.0) {
            screen.beginShowTransition();
        } else {
            screen.clearTransition();
            screen.setVisible(true);
            if (screen.getRoot() != null) {
                screen.getRoot().setAlpha(1.0f);
            }
        }
        screen.onShow();
        screen.setLayoutDirection(layoutDirection);
        screen.setOrigin(originX, originY);
        applyUiFrame(screen);
        screen.layout(logicalWidth, logicalHeight);
        if (opensModal && uiAudio != null && screen.getRoot() != null) {
            uiAudio.cue(screen.getRoot(), SpatialUiAudioCueEngine.Kind.OPEN);
        }
        if (focusedNode != null && !screen.isVisible()) {
            focusedNode.setFocused(false);
            focusedNode = null;
        }
        if (screen.isModal() && focusedNode != null) {
            focusRestoreStack.push(focusedNode);
            focusedNode.setFocused(false);
            focusedNode = null;
        }
    }

    /**
     * Pushes a sub-menu screen onto the LIFO navigation breadcrumb stack and shows it ({@code #0378}).
     *
     * @param subScreen sub-menu screen to show
     */
    public void pushSubScreen(Screen subScreen) {
        Objects.requireNonNull(subScreen, "subScreen must not be null");
        breadcrumbStack.push(subScreen.getName());
        showScreen(subScreen);
    }

    /**
     * Pops and hides the top sub-menu screen from the LIFO breadcrumb stack ({@code #0378}).
     *
     * @return {@code true} if a sub-screen was popped and hidden
     */
    public boolean popSubScreen() {
        if (breadcrumbStack.isEmpty()) {
            return false;
        }
        String name = breadcrumbStack.pop();
        return hideScreenImmediate(name);
    }

    /**
     * Returns current sub-screen breadcrumb stack depth.
     *
     * @return number of open sub-screens on stack
     */
    public int getBreadcrumbDepth() {
        return breadcrumbStack.size();
    }

    /**
     * Replaces an existing live-reloaded screen cleanly without duplicate entries ({@code #0395}).
     *
     * @param updatedScreen replacement screen instance
     */
    public void replaceScreen(Screen updatedScreen) {
        Objects.requireNonNull(updatedScreen, "updatedScreen must not be null");
        Screen prev = screens.get(updatedScreen.getName());
        boolean wasVisible = prev != null && prev.isVisible();
        resetFocusForReload();
        screens.put(updatedScreen.getName(), updatedScreen);
        if (wasVisible) {
            showScreen(updatedScreen);
        }
    }

    /**
     * Clears any stale widget focus/hover pointers cleanly across live script reloads ({@code #0420}).
     */
    public void resetFocusForReload() {
        if (focusedNode != null) {
            focusedNode.setFocused(false);
            focusedNode = null;
        }
        tooltips.reset();
        focusRestoreStack.clear();
    }

    /**
     * Executes {@code showScreen}.
     *
     * @param name the name argument
     * @return the resulting value
     */
    public boolean showScreen(String name) {
        Screen s = screens.get(name);
        if (s == null) {
            return false;
        }
        showScreen(s);
        return true;
    }

    /**
     * Executes {@code hideScreen}.
     *
     * @param name the name argument
     * @return the resulting value
     */
    public boolean hideScreen(String name) {
        Screen s = screens.get(name);
        if (s == null) {
            return false;
        }
        if (s.isVisible()) {
            clearFocusIfOwnedBy(s);
            if (s.getTransitionDurationSeconds() > 0.0) {
                s.beginHideTransition();
            } else {
                s.clearTransition();
                s.setVisible(false);
                s.onHide();
            }
            if (s.isModal()) {
                restoreSavedFocus();
            }
            if (soundCueListener != null) {
                soundCueListener.accept(UiPolishAndServices.UiCue.BACK);
            }
        }
        return true;
    }

    /**
     * Hides a screen immediately without playing any fade-out transition.
     *
     * @param name canonical screen name
     * @return {@code true} if the screen is registered
     */
    public boolean hideScreenImmediate(String name) {
        Screen s = screens.get(name);
        if (s == null) {
            return false;
        }
        if (s.isVisible()) {
            clearFocusIfOwnedBy(s);
            s.clearTransition();
            s.setVisible(false);
            s.onHide();
            if (s.isModal()) {
                restoreSavedFocus();
            }
            if (soundCueListener != null) {
                soundCueListener.accept(UiPolishAndServices.UiCue.BACK);
            }
        }
        return true;
    }

    private void restoreSavedFocus() {
        while (!focusRestoreStack.isEmpty()) {
            UiNode candidate = focusRestoreStack.pop();
            if (candidate != null && candidate.isVisible() && candidate.isEnabled() && candidate.isFocusable()) {
                if (focusedNode != null) {
                    focusedNode.setFocused(false);
                }
                focusedNode = candidate;
                focusedNode.setFocused(true);
                announceFocusedNode(focusedNode);
                return;
            }
        }
    }

    private void clearFocusIfOwnedBy(Screen screen) {
        if (focusedNode == null) {
            return;
        }
        if (screen.getRoot() == null || containsNode(screen.getRoot(), focusedNode)) {
            focusedNode.setFocused(false);
            focusedNode = null;
        }
    }

    private static boolean containsNode(UiNode root, UiNode target) {
        if (root == target) {
            return true;
        }
        for (UiNode child : root.getChildren()) {
            if (containsNode(child, target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@code toggleScreen}.
     *
     * @param name the name argument
     * @return the resulting value
     */
    public boolean toggleScreen(String name) {
        Screen s = screens.get(name);
        if (s == null) {
            return false;
        }
        if (s.isVisible()) {
            hideScreen(name);
        } else {
            showScreen(s);
        }
        return true;
    }

    /**
     * Executes {@code getScreen}.
     *
     * @param name the name argument
     * @return the resulting value
     */
    public Screen getScreen(String name) {
        return screens.get(name);
    }

    /**
     * Returns the visibleScreensSorted value.
     *
     * @return the resulting value
     */
    public List<Screen> getVisibleScreensSorted() {
        List<Screen> visible = new ArrayList<>();
        for (Screen s : screens.values()) {
            if (s.isVisible()) {
                visible.add(s);
            }
        }
        visible.sort(Comparator.comparingInt(Screen::getZOrder));
        return visible;
    }

    /**
     * Returns the topModalScreen value.
     *
     * @return the resulting value
     */
    public Screen getTopModalScreen() {
        List<Screen> sorted = getVisibleScreensSorted();
        for (int i = sorted.size() - 1; i >= 0; i--) {
            if (sorted.get(i).isModal()) {
                return sorted.get(i);
            }
        }
        return null;
    }

    /**
     * Returns whether modalActive is active.
     *
     * @return the resulting value
     */
    public boolean isModalActive() {
        return getTopModalScreen() != null;
    }

    /**
     * Returns visible screens eligible for input in top-to-bottom order (stopping at the topmost modal screen).
     *
     * @return immutable-order list of visible input-eligible screens
     */
    public List<Screen> getInputEligibleScreensTopDown() {
        List<Screen> sorted = getVisibleScreensSorted();
        List<Screen> eligible = new ArrayList<>();
        for (int i = sorted.size() - 1; i >= 0; i--) {
            Screen s = sorted.get(i);
            eligible.add(s);
            if (s.isModal()) {
                break;
            }
        }
        return eligible;
    }

    /**
     * Setzt die Bewegungs-Präferenzen ({@code #1911}); sie wirken ab dem nächsten Frame.
     *
     * @param matrix Matrix oder {@code null}
     */
    public void setMotionMatrix(MotionSensitivityMatrix matrix) {
        this.motionMatrix = matrix;
    }

    /**
     * Executes {@code update}.
     *
     * @param dt the dt argument
     * @param input the input argument
     */
    public void update(double dt, InputManager input) {
        frameSeconds = dt;
        // Vor jedem fruehen Ausstieg: ohne Screen nimmt die Oberflaeche keinen Druck.
        lastPressHandled = false;
        List<Screen> sorted = getVisibleScreensSorted();
        if (actionGlyphResolver != null && input != null) {
            actionGlyphResolver.observe(input);
        }
        for (Screen s : sorted) {
            if (TOOLTIP_OVERLAY_NAME.equals(s.getName())) {
                continue;
            }
            if (actionGlyphResolver != null && s.getRoot() != null) {
                bindActionGlyphs(s.getRoot(), actionGlyphResolver);
            }
            s.setLayoutDirection(layoutDirection);
            s.setSpringOvershootAllowed(motionMatrix == null
                    || motionMatrix.isAllowed(MotionSensitivityMatrix.Effect.SPRING_OVERSHOOT));
            s.setOrigin(originX, originY);
            applyUiFrame(s);
            s.layout(logicalWidth, logicalHeight);
            s.update(dt);
            if (s.advanceTransition(dt)) {
                clearFocusIfOwnedBy(s);
                s.setVisible(false);
                s.onHide();
            }
        }
        enforceFocusTrap();
        if (input != null && focusedNode instanceof HoldDeleteButton hold) {
            hold.releaseUnlessKeyDown(input);
        }
        if (input != null) {
            if (input.isCursorCaptured()) {
                tooltips.reset();
                tooltipOverlayScreen.setVisible(false);
            } else {
                updateHoverTooltip(dt, input);
            }
            routeInput(input);
            routeGamepadNavigation(dt, input);
        }
        Arrays.fill(widgetSuppressedKeys, false);
    }

    private void updateHoverTooltip(double dt, InputManager input) {
        float lx = (float) input.getLogicalMouseX();
        float ly = (float) input.getLogicalMouseY();
        UiNode hit = null;
        Screen owner = null;
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (TOOLTIP_OVERLAY_NAME.equals(s.getName()) || s.getRoot() == null) {
                continue;
            }
            hit = findTooltipNodeAt(s.getRoot(), s.localX(lx), s.localY(ly));
            if (hit != null) {
                owner = s;
                break;
            }
        }
        // Tastaturfokus zeigt den Tooltip am Element (#1961); Laufschrift-Beschriftungen auch ohne Tastatur.
        if (hit == null && focusedNode != null && !focusedNode.getTooltipText().isBlank()
                && (InputModality.keyboardNavigation() || focusedNode instanceof SmartFocusMarqueeLabel)) {
            hit = focusedNode;
            owner = null;
        }
        UiNode shown = tooltips.update(hit, dt);
        if (shown == null) {
            tooltipOverlayScreen.setVisible(false);
            return;
        }
        if (owner == null) {
            // Am Element ausrichten: aus den Layoutkoordinaten seines Screens zurück auf den Canvas.
            Screen focusScreen = screenOf(shown);
            float scale = focusScreen == null ? 1.0f : focusScreen.uiScale();
            float shiftX = focusScreen == null ? 0.0f : -focusScreen.localX(0.0f) * scale;
            float shiftY = focusScreen == null ? 0.0f : -focusScreen.localY(0.0f) * scale;
            lx = shiftX + shown.getBounds().x() * scale;
            ly = shiftY + shown.getBounds().bottom() * scale;
        }
        String text = shown.getTooltipText();
        if (text == null || text.isBlank()) {
            tooltipOverlayScreen.setVisible(false);
            return;
        }
        tooltipLabel.setText(text);
        float boxW = Math.min(460.0f, Math.max(160.0f, text.length() * 11.0f + 28.0f));
        float boxH = 44.0f;
        float boxX = Math.max(0.0f, Math.min(logicalWidth - boxW, lx - originX + 14.0f));
        float boxY = Math.max(0.0f, Math.min(logicalHeight - boxH, ly - originY + 18.0f));
        tooltipOverlayRoot.clearChildren();
        tooltipOverlayRoot.addChildAt(tooltipBox, boxX, boxY, boxW, boxH);
        tooltipOverlayScreen.setVisible(true);
        tooltipOverlayScreen.setOrigin(originX, originY);
        tooltipOverlayScreen.layout(logicalWidth, logicalHeight);
    }

    private Screen screenOf(UiNode node) {
        UiNode root = node;
        while (root.getParent() != null) {
            root = root.getParent();
        }
        for (Screen s : screens.values()) {
            if (s.getRoot() == root) {
                return s;
            }
        }
        return null;
    }

    /**
     * Verzögerungs- und Gruppenregeln der Tooltips ({@code #1961}).
     *
     * @return Verwalter
     */
    public TooltipLockManager tooltips() {
        return tooltips;
    }

    private static UiNode findTooltipNodeAt(UiNode node, float lx, float ly) {
        if (node == null || !node.isVisible()) {
            return null;
        }
        List<UiNode> children = node.paintOrder();
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode nested = findTooltipNodeAt(children.get(i), lx, ly);
            if (nested != null) {
                return nested;
            }
        }
        if (node.getBounds().contains(lx, ly)
                && node.getTooltipText() != null
                && !node.getTooltipText().isBlank()) {
            return node;
        }
        return null;
    }

    /**
     * Gibt einem Widget den Fokus.
     *
     * @param node Widget
     */
    public void requestFocus(UiNode node) {
        if (focusedNode != null) {
            focusedNode.setFocused(false);
        }
        focus(node);
    }

    private void routeGamepadNavigation(double dt, InputManager input) {
        boolean confirmSuppressed = gamepadConfirmSuppressed;
        gamepadConfirmSuppressed = false;
        boolean xDown = input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_X);
        boolean xPressed = stageActive && xDown && !padXWasDown;
        padXWasDown = xDown;
        if (!stageOwnsNavigation) {
            scrollWithRightStick(dt, input);
        }
        // Auch beim Laufen abfragen: gehaltene Tasten loesen spaeter keine neue Flanke aus.
        List<GamepadNavigationRouter.NavigationDirection> navEvents = gamepadRouter.poll(input, Math.max(0.0, dt));
        if (focusedNode instanceof OnScreenVirtualKeyboard keys && keys.isVisible()) {
            // Die Bildschirmtastatur belegt Tasten und Steuerkreuz selbst (#1921).
            keys.gamepad(input);
            return;
        }
        if (stageOwnsNavigation) {
            return;
        }
        if (xPressed) {
            // In der 3D-Welt wirkt X wie A.
            navEvents = new ArrayList<>(navEvents);
            navEvents.add(GamepadNavigationRouter.NavigationDirection.CONFIRM);
        }
        if (navEvents.isEmpty()) {
            return;
        }
        InputModality.navigationUsed();
        List<Screen> eligible = getInputEligibleScreensTopDown();
        Screen focusTarget = findTopFocusableScreen(eligible);
        for (GamepadNavigationRouter.NavigationDirection dir : navEvents) {
            if (consumedActions.contains(dir.name().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (focusedNode instanceof GamepadNavigationCapture capture && capture.navigate(dir)) {
                continue;
            }
            switch (dir) {
                case UP, DOWN, LEFT, RIGHT -> {
                    if (focusTarget != null) {
                        moveFocus(focusTarget, SpatialFocusNavigator.Direction.valueOf(dir.name()));
                    }
                }
                case CONFIRM -> {
                    if (!confirmSuppressed && hasActiveFocus()) {
                        focusedNode.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
                        eligible = getInputEligibleScreensTopDown();
                        focusTarget = findTopFocusableScreen(eligible);
                    }
                }
                case CANCEL -> {
                    Screen topModal = getTopModalScreen();
                    if (topModal == null) {
                        clearFocus();
                    } else if (topModal instanceof ConfirmationDialogScreen dialog) {
                        dialog.cancel();
                    } else if (!MainMenuScreen.SCREEN_NAME.equals(topModal.getName())) {
                        hideScreenImmediate(topModal.getName());
                        eligible = getInputEligibleScreensTopDown();
                        focusTarget = findTopFocusableScreen(eligible);
                    }
                }
            }
        }
    }

    private void clearFocus() {
        if (focusedNode != null) {
            focusedNode.setFocused(false);
            focusedNode = null;
        }
    }

    /**
     * Liefert, ob das fokussierte Widget sichtbar, aktiv und Teil eines eingabeberechtigten Screens ist.
     *
     * @return {@code true}, wenn „Bestätigen“ ein Widget auslösen würde
     */
    boolean hasActiveFocus() {
        if (focusedNode == null || !focusedNode.isVisible() || !focusedNode.isEnabled()) {
            return false;
        }
        return getInputEligibleScreensTopDown().stream()
                .anyMatch(s -> s.getRoot() != null && containsNode(s.getRoot(), focusedNode));
    }

    /**
     * Wem Stick, Steuerkreuz und Pfeile gehoeren, solange eine 3D-Buehne steht.
     *
     * @param active   eine Buehne steht (X wirkt dann wie A)
     * @param walking  die Figur steuert: keine Fokusbewegung, kein Bestaetigen
     * @param menuMode Menuemodus: alle sichtbaren Knoepfe sind erreichbar
     */
    void setStageNavigation(boolean active, boolean walking, boolean menuMode) {
        boolean entersWalking = walking && !stageOwnsNavigation;
        boolean entersMenu = menuMode && !stageMenuMode;
        boolean leavesMenu = !menuMode && stageMenuMode;
        stageActive = active;
        stageOwnsNavigation = walking;
        stageMenuMode = menuMode;
        if (entersWalking || leavesMenu) {
            clearFocus();
        }
        if (entersMenu) {
            clearFocus();
            List<UiNode> focusables = allFocusables();
            if (!focusables.isEmpty()) {
                InputModality.navigationUsed();
                focus(focusables.stream().filter(TextButton.class::isInstance).findFirst()
                        .orElse(focusables.get(0)));
            }
        }
    }

    // Menuemodus: HUD und Schnellleiste zusammen, oberster Screen zuerst.
    private List<UiNode> allFocusables() {
        List<UiNode> focusables = new ArrayList<>();
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (s.getRoot() != null) {
                collectFocusables(s.getRoot(), focusables);
            }
        }
        return focusables;
    }

    // Eingaben, die ein @Draw-Zeichner genommen hat: sie erreichen weder Belegungen noch Widgets noch den Fokus.
    void consume(Set<Integer> keys, Set<String> actions) {
        consumedKeys = keys;
        consumedActions = actions;
    }

    /** Verhindert, dass die A-Taste dieses Frames zusätzlich ein Widget auslöst. */
    void suppressGamepadConfirm() {
        gamepadConfirmSuppressed = true;
    }

    private void scrollWithRightStick(double dt, InputManager input) {
        float stick = input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);
        if (focusedNode instanceof DualStickInventoryMode inventory) {
            inventory.applyRightStick(input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X), stick, dt);
            return;
        }
        if (stick == 0.0f) {
            return;
        }
        for (Screen s : getInputEligibleScreensTopDown()) {
            Viewport viewport = findViewport(s.getRoot());
            if (viewport != null) {
                viewport.setScrollY(viewport.getScrollY() + stick * (float) (STICK_SCROLL_PIXELS_PER_SECOND * dt));
                return;
            }
        }
    }

    private static Viewport findViewport(UiNode node) {
        if (node == null || !node.isVisible()) {
            return null;
        }
        if (node instanceof Viewport viewport) {
            return viewport;
        }
        for (UiNode child : node.getChildren()) {
            Viewport found = findViewport(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * Reserviert eine Taste für eine Eingabehilfe (Switch-Scanning, {@code #1881}): sie erreicht weder
     * Screen-Belegungen noch Widgets.
     *
     * @param key GLFW-Tastencode oder {@code -1}
     */
    public void setReservedKey(int key) {
        this.reservedKey = key;
    }

    /**
     * Executes {@code routeInput}.
     *
     * @param input the input argument
     */
    public void routeInput(InputManager input) {
        List<Screen> eligible = getInputEligibleScreensTopDown();
        if (eligible.isEmpty()) {
            return;
        }

        float lx = (float) input.getLogicalMouseX();
        float ly = (float) input.getLogicalMouseY();

        // Clear hover on blocked screens below modal
        Screen topModal = getTopModalScreen();
        if (topModal != null) {
            for (Screen s : getVisibleScreensSorted()) {
                if (!eligible.contains(s) && s.getRoot() != null) {
                    s.getRoot().setHoveredDeep(false);
                }
            }
        }

        if (input.isCursorCaptured()) {
            // Die gefangene Maus gehoert der Buehne: kein Zeigen, Klicken oder Rollen in der Oberflaeche.
            for (Screen s : eligible) {
                if (s.getRoot() != null) {
                    s.getRoot().setHoveredDeep(false);
                }
            }
            for (int btn = 0; btn < InputManager.MOUSE_BUTTON_COUNT; btn++) {
                previousButtons[btn] = input.isMouseButtonDown(btn);
            }
            input.consumeScrollY();
            routeKeys(input);
            return;
        }

        float sliderBefore = sliderValue(audioHovered);
        dispatchMouseMove(lx, ly);
        tickSlider(audioHovered, sliderBefore);
        if (uiAudio != null) {
            UiNode under = interactiveAt(lx, ly);
            if (under != audioHovered && under != null) {
                uiAudio.cue(under, SpatialUiAudioCueEngine.Kind.HOVER);
            }
            if (!input.isMouseButtonDown(0)) {
                audioHovered = under;
            }
        }

        UiNode.setActiveModifiers(buildModsMask(input));
        for (int btn = 0; btn < InputManager.MOUSE_BUTTON_COUNT; btn++) {
            boolean down = input.isMouseButtonDown(btn);
            boolean justPressed = down && !previousButtons[btn];
            boolean justReleased = !down && previousButtons[btn];
            previousButtons[btn] = down;

            if (justPressed) {
                boolean handled = dispatchMouseDown(lx, ly, btn);
                if (btn == 0) {
                    lastPressHandled = handled;
                }
            } else if (justReleased) {
                dispatchMouseUp(lx, ly, btn);
            }
        }

        double scrollY = input.consumeScrollY();
        if (Math.abs(scrollY) > 1e-6) {
            dispatchMouseScroll(lx, ly, scrollY);
        }
        routeKeys(input);
    }

    // Eigene Tastenwiederholung (#1996) für Zeichentasten, Pfeile, Rücktaste und Entfernen.
    private void repeatKey(InputManager input, double dt, int mods) {
        if (repeatKey < 0) {
            return;
        }
        if (!de.swfdtf.core.InputTiming.ownsKeyRepeat() || !input.isKeyDown(repeatKey)) {
            repeatKey = -1;
            return;
        }
        repeatHeld += dt;
        while (repeatHeld >= repeatNext - 1.0e-9) {
            repeatNext += de.swfdtf.core.InputTiming.repeatIntervalSeconds();
            if (repeatChars.isEmpty()) {
                dispatchKeyPressed(repeatKey, mods);
            } else {
                repeatChars.chars().forEach(c -> dispatchCharTyped((char) c));
            }
        }
    }

    private void startRepeat(int key, String typed) {
        boolean editing = key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE
                || key >= GLFW.GLFW_KEY_RIGHT && key <= GLFW.GLFW_KEY_UP;
        if (de.swfdtf.core.InputTiming.ownsKeyRepeat() && (editing || !typed.isEmpty())) {
            repeatKey = key;
            repeatChars = editing ? "" : typed;
            repeatHeld = 0.0;
            repeatNext = de.swfdtf.core.InputTiming.repeatDelaySeconds();
        }
    }

    private void routeKeys(InputManager input) {
        String typed = input.drainTypedChars();
        if (!typed.isEmpty()) {
            for (int i = 0; i < typed.length(); i++) {
                dispatchCharTyped(typed.charAt(i));
            }
        }

        int mods = buildModsMask(input);
        repeatKey(input, frameSeconds, mods);
        for (int key = 32; key < previousTrackedKeys.length; key++) {
            boolean down = input.isKeyDown(key);
            boolean justPressed = down && !previousTrackedKeys[key];
            previousTrackedKeys[key] = down;
            if (justPressed && key != reservedKey && !consumedKeys.contains(key)) {
                dispatchKeyPressed(key, mods);
                startRepeat(key, typed);
            }
        }
    }

    /**
     * Meldet die Zeigerposition an alle bedienbaren Screens.
     *
     * @param lx Canvas-X
     * @param ly Canvas-Y
     */
    public void dispatchMouseMove(float lx, float ly) {
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (s.getRoot() != null) {
                s.getRoot().dispatchMouseMove(s.localX(lx), s.localY(ly));
            }
        }
    }

    /**
     * Executes {@code dispatchMouseDown}.
     *
     * @param lx the lx argument
     * @param ly the ly argument
     * @param button the button argument
     * @return the resulting value
     */
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        InputModality.pointerUsed();
        if (haptics != null && button == 0) {
            for (Screen s : getInputEligibleScreensTopDown()) {
                if (disabledControlAt(s.getRoot(), s.localX(lx), s.localY(ly))) {
                    haptics.denied();
                    break;
                }
                if (s.isModal()) {
                    break;
                }
            }
        }
        if (uiAudio != null) {
            UiNode hit = interactiveAt(lx, ly);
            if (hit != null) {
                audioHovered = hit;
                float before = sliderValue(hit);
                boolean handled = dispatchMouseDownToScreens(lx, ly, button);
                uiAudio.cue(hit, SpatialUiAudioCueEngine.Kind.CLICK);
                tickSlider(hit, before);
                return handled;
            }
        }
        return dispatchMouseDownToScreens(lx, ly, button);
    }

    private boolean dispatchMouseDownToScreens(float lx, float ly, int button) {
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (s.getRoot() != null && s.getRoot().dispatchMouseDown(s.localX(lx), s.localY(ly), button)) {
                return true;
            }
            if (s.isModal()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@code dispatchMouseUp}.
     *
     * @param lx the lx argument
     * @param ly the ly argument
     * @param button the button argument
     * @return the resulting value
     */
    public boolean dispatchMouseUp(float lx, float ly, int button) {
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (s.getRoot() != null && s.getRoot().dispatchMouseUp(s.localX(lx), s.localY(ly), button)) {
                return true;
            }
            if (s.isModal()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@code dispatchMouseScroll}.
     *
     * @param lx the lx argument
     * @param ly the ly argument
     * @param scrollY the scrollY argument
     * @return the resulting value
     */
    public boolean dispatchMouseScroll(float lx, float ly, double scrollY) {
        UiNode scrolled = uiAudio == null ? null : interactiveAt(lx, ly);
        if (scrolled != null) {
            uiAudio.cue(scrolled, SpatialUiAudioCueEngine.Kind.SCROLL);
        }
        for (Screen s : getInputEligibleScreensTopDown()) {
            UiNode area = haptics == null ? null : scrollableAt(s.getRoot(), s.localX(lx), s.localY(ly));
            double offset = area == null ? 0.0 : scrollOffset(area);
            if (s.getRoot() != null && s.getRoot().dispatchMouseScroll(s.localX(lx), s.localY(ly), scrollY)
                    || s.pan(0.0f, (float) -scrollY * 48.0f)) {
                if (area != null && scrollOffset(area) == offset) {
                    haptics.scrollEnd();
                }
                return true;
            }
            if (s.isModal()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@code dispatchKeyPressed}.
     *
     * @param key the key argument
     * @param mods the mods argument
     * @return the resulting value
     */
    public boolean dispatchKeyPressed(int key, int mods) {
        if (oneHandedMode != null && oneHandedMode.isEnabled()) {
            if (oneHandedMode.latch(key)) {
                return true;
            }
            mods = oneHandedMode.consume(mods);
        }
        enforceFocusTrap();
        InputModality.keyUsed(key);
        for (IntConsumer observer : keyObservers) {
            observer.accept(key);
        }
        List<Screen> eligible = getInputEligibleScreensTopDown();
        if (key == GLFW.GLFW_KEY_TAB && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            if (cycleActiveTabPanel(eligible, (mods & GLFW.GLFW_MOD_SHIFT) != 0)) {
                return true;
            }
        }
        // Beim Laufen gehoeren die Pfeile der Figur, nicht dem Fokus.
        boolean walkingArrow = stageOwnsNavigation && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN
                || key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT);
        for (Screen s : eligible) {
            if (TOOLTIP_OVERLAY_NAME.equals(s.getName())) {
                continue;
            }
            if (s.triggerKeyBindings(key, mods)) {
                return true;
            }
            if (walkingArrow) {
                if (s.isModal()) {
                    break;
                }
                continue;
            }
            boolean widgetSuppressed = key >= 0 && key < widgetSuppressedKeys.length && widgetSuppressedKeys[key];
            float sliderBefore = sliderValue(focusedNode);
            if (!widgetSuppressed && s.getRoot() != null && s.getRoot().dispatchKeyPressed(key, mods)) {
                tickSlider(focusedNode, sliderBefore);
                return true;
            }
            if (s.isModal()) {
                break;
            }
        }
        boolean isReverseFocus = key == GLFW.GLFW_KEY_UP
                || key == GLFW.GLFW_KEY_LEFT
                || (key == GLFW.GLFW_KEY_TAB && (mods & GLFW.GLFW_MOD_SHIFT) != 0);
        boolean isForwardFocus = key == GLFW.GLFW_KEY_DOWN
                || key == GLFW.GLFW_KEY_RIGHT
                || (key == GLFW.GLFW_KEY_TAB && (mods & GLFW.GLFW_MOD_SHIFT) == 0);
        if ((isReverseFocus || isForwardFocus) && !walkingArrow && !eligible.isEmpty()) {
            Screen target = findTopFocusableScreen(eligible);
            if (target != null) {
                SpatialFocusNavigator.Direction direction = switch (key) {
                    case GLFW.GLFW_KEY_UP -> SpatialFocusNavigator.Direction.UP;
                    case GLFW.GLFW_KEY_DOWN -> SpatialFocusNavigator.Direction.DOWN;
                    case GLFW.GLFW_KEY_LEFT -> SpatialFocusNavigator.Direction.LEFT;
                    case GLFW.GLFW_KEY_RIGHT -> SpatialFocusNavigator.Direction.RIGHT;
                    default -> null;
                };
                if (direction != null) {
                    moveFocus(target, direction);
                } else {
                    cycleFocus(target, isReverseFocus);
                }
            }
            return true;
        }
        return isModalActive();
    }

    /**
     * Setzt den Einhand-Modus mit einrastenden Modifiern ({@code #1907}).
     *
     * @param mode Modus oder {@code null}
     */
    public void setOneHandedMode(OneHandedAccessibilityMode mode) {
        this.oneHandedMode = mode;
    }

    /**
     * Executes {@code dispatchCharTyped}.
     *
     * @param ch the ch argument
     * @return the resulting value
     */
    public boolean dispatchCharTyped(char ch) {
        for (Screen s : getInputEligibleScreensTopDown()) {
            if (s.getRoot() != null && s.getRoot().dispatchCharTyped(ch)) {
                return true;
            }
            if (s.isModal()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@code cycleFocus}.
     *
     * @param screen the screen argument
     * @param reverse the reverse argument
     */
    public void cycleFocus(Screen screen, boolean reverse) {
        List<UiNode> focusables = new ArrayList<>();
        collectFocusables(focusScope(screen), focusables);
        orderForTab(focusables);
        if (focusables.isEmpty()) {
            return;
        }
        int currentIndex = focusedNode != null ? focusables.indexOf(focusedNode) : -1;
        if (focusedNode != null) {
            focusedNode.setFocused(false);
        }
        int nextIndex = reverse
                ? (currentIndex <= 0 ? focusables.size() - 1 : currentIndex - 1)
                : (currentIndex + 1) % focusables.size();
        focus(focusables.get(nextIndex));
    }

    /** Skip-Links zuerst, dann positive Tab-Indizes aufsteigend, dann Baumreihenfolge ({@code #1903}). */
    private static void orderForTab(List<UiNode> focusables) {
        focusables.removeIf(n -> n.getTabIndex() < 0);
        focusables.sort(Comparator.comparingInt((UiNode n) -> n instanceof SkipNavigationLink ? 0 : 1)
                .thenComparingInt(n -> n.getTabIndex() > 0 ? n.getTabIndex() : Integer.MAX_VALUE));
    }

    /** Fokussiert das Ziel eines Skip-Links oder dessen erstes fokussierbares Kind ({@code #1903}). */
    void focusFirstIn(UiNode target) {
        List<UiNode> focusables = new ArrayList<>();
        collectFocusables(target, focusables);
        orderForTab(focusables);
        UiNode next = target.isFocusable() ? target : focusables.stream().findFirst().orElse(null);
        if (next != null) {
            if (focusedNode != null) {
                focusedNode.setFocused(false);
            }
            focus(next);
        }
    }

    /** D-Pad und Pfeiltasten räumlich ({@code #1833}); ohne Fokus oder Layout wie bisher zyklisch. */
    private void moveFocus(Screen screen, SpatialFocusNavigator.Direction direction) {
        List<UiNode> focusables = new ArrayList<>();
        if (stageMenuMode && !isModalActive()) {
            focusables.addAll(allFocusables());
        } else {
            collectFocusables(focusScope(screen), focusables);
        }
        boolean laidOut = focusables.stream()
                .allMatch(n -> n.getBounds().width() > 0.0f && n.getBounds().height() > 0.0f);
        if (stageMenuMode && !isModalActive()) {
            SpatialFocusNavigator.Direction d = direction;
            UiNode next = laidOut && focusables.contains(focusedNode)
                    ? SpatialFocusNavigator.of(focusables).next(focusedNode, d) : null;
            if (next == null || next == focusedNode) {
                // Ohne Nachbarn in der Richtung reihum, damit HUD und Schnellleiste beide erreichbar sind.
                boolean reverse = d == SpatialFocusNavigator.Direction.UP
                        || d == SpatialFocusNavigator.Direction.LEFT;
                int index = focusables.indexOf(focusedNode);
                if (focusables.isEmpty()) {
                    return;
                }
                next = focusables.get(index < 0 ? 0
                        : Math.floorMod(index + (reverse ? -1 : 1), focusables.size()));
            }
            clearFocus();
            focus(next);
            return;
        }
        if (!laidOut || !focusables.contains(focusedNode)) {
            cycleFocus(screen, direction == SpatialFocusNavigator.Direction.UP
                    || direction == SpatialFocusNavigator.Direction.LEFT);
            return;
        }
        SpatialFocusNavigator navigator = SpatialFocusNavigator.of(focusables);
        UiNode target = navigator.next(focusedNode, direction);
        boolean vertical = direction == SpatialFocusNavigator.Direction.UP
                || direction == SpatialFocusNavigator.Direction.DOWN;
        if (target == focusedNode || (vertical && !navigator.singleDirectionReachesAll(focusedNode, direction))) {
            // Keine räumliche Fortsetzung (z. B. Abwärts in einer Reihe): wie bisher zyklisch weiter.
            cycleFocus(screen, direction == SpatialFocusNavigator.Direction.UP
                    || direction == SpatialFocusNavigator.Direction.LEFT);
            return;
        }
        focusedNode.setFocused(false);
        focus(target);
    }

    private void focus(UiNode node) {
        focusedNode = node;
        focusedNode.setFocused(true);
        announceFocusedNode(focusedNode);
        if (uiAudio != null) {
            uiAudio.cue(node, SpatialUiAudioCueEngine.Kind.HOVER);
        }
        if (soundCueListener != null) {
            soundCueListener.accept(UiPolishAndServices.UiCue.HOVER);
        }
    }

    private void announceFocusedNode(UiNode node) {
        if (focusNarrator == null || node == null) {
            return;
        }
        String label = switch (node) {
            case TextButton btn -> btn.getText();
            case SegmentedControl seg -> seg.getSelectedOption();
            case SkipNavigationLink link -> link.label();
            case Slider sl -> String.format(java.util.Locale.ROOT, "Slider %.2f", sl.getValue());
            default -> node.getId().isBlank() ? node.getClass().getSimpleName() : node.getId();
        };
        if (label != null && !label.isBlank()) {
            focusNarrator.accept(label);
        }
    }

    private static void collectFocusables(UiNode node, List<UiNode> out) {
        if (node == null || !node.isVisible() || !node.isEnabled()) {
            return;
        }
        if (node.isFocusable()) {
            out.add(node);
        }
        for (UiNode child : node.getChildren()) {
            collectFocusables(child, out);
        }
    }

    private static boolean cycleActiveTabPanel(List<Screen> eligible, boolean reverse) {
        for (Screen s : eligible) {
            if (TOOLTIP_OVERLAY_NAME.equals(s.getName()) || s.getRoot() == null) {
                continue;
            }
            TabPanel tabPanel = findFirstTabPanel(focusScope(s));
            if (tabPanel != null && tabPanel.getTabCount() > 0) {
                tabPanel.cycleTab(reverse);
                return true;
            }
            if (s.isModal()) {
                break;
            }
        }
        return false;
    }

    private static TabPanel findFirstTabPanel(UiNode node) {
        if (node == null || !node.isVisible()) {
            return null;
        }
        if (node instanceof TabPanel tp) {
            return tp;
        }
        for (UiNode child : node.getChildren()) {
            TabPanel found = findFirstTabPanel(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static UiNode focusScope(Screen screen) {
        FocusTrapContainer trap = FocusTrapContainer.findActive(screen.getRoot());
        return trap != null ? trap : screen.getRoot();
    }

    private static Screen findFocusTrapScreen(List<Screen> eligible) {
        for (Screen s : eligible) {
            if (FocusTrapContainer.findActive(s.getRoot()) != null) {
                return s;
            }
        }
        return null;
    }

    /** Zieht den Fokus in den aktiven {@link FocusTrapContainer}, falls er außerhalb liegt ({@code #1841}). */
    private void enforceFocusTrap() {
        Screen screen = findFocusTrapScreen(getInputEligibleScreensTopDown());
        if (screen == null) {
            return;
        }
        UiNode trap = focusScope(screen);
        if (focusedNode != null && containsNode(trap, focusedNode)) {
            return;
        }
        if (focusedNode != null) {
            focusedNode.setFocused(false);
            focusedNode = null;
        }
        cycleFocus(screen, false);
    }

    private Screen findTopFocusableScreen(List<Screen> eligible) {
        Screen trapped = findFocusTrapScreen(eligible);
        if (trapped != null) {
            return trapped;
        }
        List<UiNode> probe = new ArrayList<>();
        for (Screen s : eligible) {
            probe.clear();
            collectFocusables(s.getRoot(), probe);
            if (!probe.isEmpty()) {
                return s;
            }
        }
        return null;
    }

    /**
     * Executes {@code render}.
     *
     * @param pipeline the pipeline argument
     * @param fontManager the fontManager argument
     * @param textureManager the textureManager argument
     * @param elapsedSeconds the elapsedSeconds argument
     */
    public void render(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        Runnable draw = () -> {
            for (Screen s : getVisibleScreensSorted()) {
                s.render(pipeline, fontManager, textureManager, elapsedSeconds);
            }
        };
        if (pipeline == null) {
            draw.run();
        } else {
            pipeline.batch(draw);
        }
    }

    private static int buildModsMask(InputManager input) {
        int mods = 0;
        if (input.isShiftDown()) {
            mods |= GLFW.GLFW_MOD_SHIFT;
        }
        if (input.isCtrlDown()) {
            mods |= GLFW.GLFW_MOD_CONTROL;
        }
        if (input.isAltDown()) {
            mods |= GLFW.GLFW_MOD_ALT;
        }
        return mods;
    }

    /**
     * Verhindert, dass {@link #routeInput(InputManager)} die Flanke dieser Taste im laufenden Frame an den Widget-Baum
     * (fokussierte Buttons usw.) weiterreicht; Screen-Tastenbelegungen und Fokus-Navigation bleiben unberührt. Die
     * Markierung gilt bis zum Ende des nächsten {@link #update(double, InputManager)} (P0-Welle 9b, #2427: die
     * Weiter-Taste wirkt mit fokussiertem Widget genauso wie ohne).
     *
     * @param key GLFW-Tastencode; Werte außerhalb des verfolgten Bereichs werden ignoriert
     */
    public void suppressWidgetKeyPress(int key) {
        if (key >= 0 && key < widgetSuppressedKeys.length) {
            widgetSuppressedKeys[key] = true;
        }
    }

    /**
     * Returns the focusedNode value.
     *
     * @return the resulting value
     */
    public UiNode getFocusedNode() {
        return focusedNode;
    }

    /**
     * Returns the integrated {@link GamepadNavigationRouter} used for UI focus navigation.
     *
     * @return gamepad navigation router
     */
    public GamepadNavigationRouter getGamepadRouter() {
        return gamepadRouter;
    }

    /**
     * Returns the logicalWidth value.
     *
     * @return the resulting value
     */
    public float getLogicalWidth() {
        return logicalWidth;
    }

    /**
     * Configures optional accessibility focus narration listener (e.g., wired to TTS interrupt) ({@code #0388}).
     *
     * @param focusNarrator consumer receiving newly focused widget descriptions
     */
    public void setFocusNarrator(Consumer<String> focusNarrator) {
        this.focusNarrator = focusNarrator;
    }

    /**
     * Schaltet die räumlichen UI-Klänge zu ({@code #1938}, {@code #1946}).
     *
     * @param engine Cue-Engine oder {@code null}
     */
    public void setUiAudio(SpatialUiAudioCueEngine engine) {
        this.uiAudio = engine;
    }

    /** Ob der letzte Druck der linken Maustaste von der Oberflaeche verarbeitet wurde. */
    boolean lastPressHandled() {
        return lastPressHandled;
    }

    // Ob ein Finger an dieser Stelle der Oberflaeche gehoert (Knopf, Regler oder modaler Screen).
    boolean takesPointer(float lx, float ly) {
        return isModalActive() || interactiveAt(lx, ly) != null;
    }

    UiNode interactiveAt(float lx, float ly) {
        for (Screen s : getInputEligibleScreensTopDown()) {
            UiNode hit = s.getRoot() == null ? null : interactiveAt(s.getRoot(), s.localX(lx), s.localY(ly));
            if (hit != null || s.isModal()) {
                return hit;
            }
        }
        return null;
    }

    private static UiNode interactiveAt(UiNode node, float lx, float ly) {
        if (!node.isVisible() || !node.isEnabled() || !node.getBounds().contains(lx, ly)) {
            return null;
        }
        List<UiNode> children = node.getChildren();
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode hit = interactiveAt(children.get(i), lx, ly);
            if (hit != null) {
                return hit;
            }
        }
        return node.isFocusable() ? node : null;
    }

    private static float sliderValue(UiNode node) {
        return node instanceof Slider slider ? slider.getValue() : 0.0f;
    }

    private void tickSlider(UiNode node, float before) {
        if (node instanceof Slider slider && slider.getValue() != before) {
            if (uiAudio != null) {
                uiAudio.cue(slider, SpatialUiAudioCueEngine.Kind.TICK);
            }
            if (haptics != null && (slider.getStep() > 0.0f || slider.getValue() == slider.getMin()
                    || slider.getValue() == slider.getMax())) {
                haptics.detent();
            }
        }
    }

    /**
     * Schaltet die Rumble-Rückmeldung an UI-Grenzen zu ({@code #1975}).
     *
     * @param feedback Tor oder {@code null}
     */
    public void setHaptics(HapticUiBoundaryFeedback feedback) {
        this.haptics = feedback;
    }

    private static boolean disabledControlAt(UiNode node, float lx, float ly) {
        if (node == null || !node.isVisible() || !node.getBounds().contains(lx, ly)) {
            return false;
        }
        if (!node.isEnabled() && node.isFocusable()) {
            return true;
        }
        return node.getChildren().stream().anyMatch(child -> disabledControlAt(child, lx, ly));
    }

    // Die Rollfläche unter dem Zeiger; null, wenn keine etwas zu rollen hat.
    private static UiNode scrollableAt(UiNode node, float lx, float ly) {
        if (node == null || !node.isVisible() || !node.getBounds().contains(lx, ly)) {
            return null;
        }
        for (UiNode child : node.getChildren()) {
            UiNode hit = scrollableAt(child, lx, ly);
            if (hit != null) {
                return hit;
            }
        }
        return node instanceof Viewport v && v.getMaxScrollY() > 0.0f
                || node instanceof VirtualScrollView s && s.getMaxScrollY() > 0.0 ? node : null;
    }

    private static double scrollOffset(UiNode node) {
        return node instanceof Viewport v ? v.getScrollY() : ((VirtualScrollView) node).getScrollY();
    }

    /**
     * Legt die linke obere Ecke des Bereichs dieses Stapels fest ({@code #1942}).
     *
     * @param x linke Kante
     * @param y obere Kante
     */
    void setLogicalOrigin(float x, float y) {
        originX = x;
        originY = y;
    }

    /**
     * Meldet jeden Tastendruck mit, ohne ihn zu verbrauchen ({@code #1939}).
     *
     * @param observer Empfänger des GLFW-Tastencodes
     */
    public void addKeyObserver(IntConsumer observer) {
        keyObservers.add(Objects.requireNonNull(observer, "observer"));
    }

    /**
     * Configures optional UI sound cue listener for hover/back cues ({@code #0381}).
     *
     * @param soundCueListener listener notified on focus/back transitions
     */
    public void setSoundCueListener(Consumer<UiPolishAndServices.UiCue> soundCueListener) {
        this.soundCueListener = soundCueListener;
    }

    /**
     * Returns the logicalHeight value.
     *
     * @return the resulting value
     */
    public float getLogicalHeight() {
        return logicalHeight;
    }
}
