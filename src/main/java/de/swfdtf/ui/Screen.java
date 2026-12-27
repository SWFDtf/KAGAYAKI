package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.FieldValidatorChain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleConsumer;

/**
 * Declarative UI screen container holding a root {@link UiNode} tree, Z-order, modal flag,
 * screen-scoped keyboard shortcuts, and periodic timers.
 */
public class Screen {

    /**
     * Screen-scoped keyboard shortcut binding.
     *
     * @param glfwKey          GLFW key code
     * @param requiredModsMask required modifier bitmask
     * @param action           callback to run when triggered
     */
    public record KeyBinding(int glfwKey, int requiredModsMask, Runnable action) {
    }

    /**
     * Screen-scoped timer entry.
     */
    public static final class ScreenTimer {
        private final double intervalSeconds;
        private final boolean repeat;
        private final Runnable action;
        private double elapsed = 0.0;
        private boolean finished = false;

        /**
         * Creates a screen timer.
         *
         * @param intervalSeconds timer interval in seconds
         * @param repeat          whether the timer repeats after firing
         * @param action          callback invoked on trigger
         */
        public ScreenTimer(double intervalSeconds, boolean repeat, Runnable action) {
            this.intervalSeconds = Math.max(0.001, intervalSeconds);
            this.repeat = repeat;
            this.action = Objects.requireNonNull(action, "action must not be null");
        }

        /**
         * Advances elapsed timer time and triggers actions when the interval completes.
         *
         * @param dt delta seconds
         */
        public void update(double dt) {
            if (finished || dt <= 0.0) {
                return;
            }
            elapsed += dt;
            while (elapsed >= intervalSeconds && !finished) {
                elapsed -= intervalSeconds;
                action.run();
                if (!repeat) {
                    finished = true;
                }
            }
        }

        /**
         * Returns whether this one-shot timer has completed.
         *
         * @return {@code true} if finished
         */
        public boolean isFinished() {
            return finished;
        }
    }

    private enum TransitionState {
        IDLE,
        SHOWING,
        HIDING
    }

    private final String name;
    private int zOrder = SceneLayer.Z_SCREENS;
    private boolean modal = false;
    private boolean visible = true;
    private UiNode root;
    private final List<KeyBinding> keyBindings = new ArrayList<>();
    private final List<ScreenTimer> timers = new ArrayList<>();
    private final List<Runnable> bindings = new ArrayList<>();
    private double transitionDurationSeconds = 0.0;
    private TransitionState transitionState = TransitionState.IDLE;
    private double transitionElapsed = 0.0;
    private float transitionStartAlpha = 1.0f;
    private SpringTransitionEngine springTransitions;
    private final List<DoubleConsumer> animators = new ArrayList<>();
    private final List<Runnable> flushes = new ArrayList<>();
    private final List<Runnable> fieldSyncs = new ArrayList<>();
    private final List<FieldValidatorChain> fields = new ArrayList<>();
    private final Map<String, FieldValidatorChain> validators = new HashMap<>();
    private final Map<String, AnimationTrack.Player> keyframePlayers = new HashMap<>();
    private boolean springOvershootAllowed = true;
    private UiLayoutDirection layoutDirection = UiLayoutDirection.LTR;

    /**
     * Creates a non-modal screen with default Z-order.
     *
     * @param name canonical screen name
     */
    public Screen(String name) {
        this.name = Objects.requireNonNull(name, "name must not be null");
    }

    /**
     * Creates a screen with explicit Z-order and modality.
     *
     * @param name   canonical screen name
     * @param zOrder render layer Z-order
     * @param modal  whether the screen blocks lower input
     */
    public Screen(String name, int zOrder, boolean modal) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.zOrder = zOrder;
        this.modal = modal;
    }

    /**
     * Refreshes screen contents from backing state before layout/display.
     */
    public void onShow() {
    }

    /**
     * Invoked when the screen is hidden or dismissed.
     */
    public void onHide() {
    }

    private float originX;
    private float originY;

    /**
     * Verschiebt den Screen in einen Spieler-Viewport ({@code #1942}).
     *
     * @param x linke Kante
     * @param y obere Kante
     */
    void setOrigin(float x, float y) {
        originX = x;
        originY = y;
    }

    private float uiScale = 1.0f;
    private boolean fixedScale;
    private float insetLeft;
    private float insetTop;
    private float insetRight;
    private float insetBottom;
    private float panX;
    private float panY;
    private float overflowX;
    private float overflowY;
    private UiNode panFocus;

    /**
     * Nimmt den Screen von UI-Skalierung und Rändern aus, etwa weil er in Bühnenkoordinaten zeichnet.
     *
     * @return {@code this}
     */
    public Screen keepUnscaled() {
        this.fixedScale = true;
        return this;
    }

    void setUiFrame(float scale, float left, float top, float right, float bottom) {
        uiScale = scale;
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
    }

    /**
     * Wirksamer UI-Skalierungsfaktor dieses Screens ({@code #1960}).
     *
     * @return Faktor
     */
    public float uiScale() {
        return fixedScale ? 1.0f : uiScale;
    }

    private boolean framed() {
        return !fixedScale && (uiScale != 1.0f || insetLeft + insetTop + insetRight + insetBottom > 0.0f);
    }

    private float shiftX() {
        return framed() ? originX + insetLeft - originX * uiScale() : 0.0f;
    }

    private float shiftY() {
        return framed() ? originY + insetTop - originY * uiScale() : 0.0f;
    }

    /**
     * Rechnet eine Canvas-Koordinate in die Layoutkoordinaten dieses Screens um.
     *
     * @param x Canvas-X
     * @return Layout-X
     */
    public float localX(float x) {
        return (x - shiftX()) / uiScale();
    }

    /**
     * Wie {@link #localX(float)} für die Senkrechte.
     *
     * @param y Canvas-Y
     * @return Layout-Y
     */
    public float localY(float y) {
        return (y - shiftY()) / uiScale();
    }

    /**
     * Verschiebt den Inhalt, wenn er skaliert nicht auf den Canvas passt.
     *
     * @param dx Pixel nach rechts im Inhalt
     * @param dy Pixel nach unten im Inhalt
     * @return {@code true}, wenn sich etwas bewegt hat
     */
    boolean pan(float dx, float dy) {
        float x = Math.clamp(panX + dx, 0.0f, overflowX);
        float y = Math.clamp(panY + dy, 0.0f, overflowY);
        boolean moved = x != panX || y != panY;
        panX = x;
        panY = y;
        return moved;
    }

    /**
     * Resolves layout of the root {@link UiNode} tree within the logical viewport.
     *
     * @param logicalWidth  logical viewport width
     * @param logicalHeight logical viewport height
     */
    public void layout(float logicalWidth, float logicalHeight) {
        if (root == null) {
            return;
        }
        if (!framed()) {
            layoutRoot(new Rect2f(originX, originY, logicalWidth, logicalHeight), logicalWidth, logicalHeight);
            return;
        }
        float w = (logicalWidth - insetLeft - insetRight) / uiScale;
        float h = (logicalHeight - insetTop - insetBottom) / uiScale;
        // Fest platzierte Kinder sind für den Basis-Canvas entworfen und werden an die Ränder gebunden.
        Fixed.designCanvas(logicalWidth, logicalHeight, w, h);
        try {
            layoutRoot(new Rect2f(originX, originY, w, h), w, h);
            measureOverflow(w, h);
            // Mit Überhang auf der größeren Fläche layouten; Spalten können dabei wandern, deshalb neu messen.
            float areaWidth = w + overflowX;
            float areaHeight = h + overflowY;
            if (areaWidth > w || areaHeight > h) {
                layoutRoot(new Rect2f(originX, originY, areaWidth, areaHeight), w, h);
                measureOverflow(w, h);
            }
            followFocus(w, h);
            pan(0.0f, 0.0f);
            if (panX > 0.0f || panY > 0.0f) {
                layoutRoot(new Rect2f(originX - panX, originY - panY, areaWidth, areaHeight), w, h);
            }
        } finally {
            Fixed.designCanvas(0.0f, 0.0f, 0.0f, 0.0f);
        }
    }

    private void layoutRoot(Rect2f area, float viewWidth, float viewHeight) {
        root.layout(area);
        for (int pass = 0; pass < UiResponsive.MAX_PASSES
                && (UiResponsive.apply(root, viewWidth, viewHeight)
                | UiCssSizes.apply(root, viewWidth, viewHeight)); pass++) {
            root.layout(area);
        }
        UiCssSizes.finish(root);
        RtlLayoutMirror.apply(root, layoutDirection);
    }

    private void measureOverflow(float w, float h) {
        float[] extent = {originX + w, originY + h};
        extent(root, extent);
        overflowX = extent[0] - originX - w > 1.0f ? extent[0] - originX - w + 16.0f : 0.0f;
        overflowY = extent[1] - originY - h > 1.0f ? extent[1] - originY - h + 16.0f : 0.0f;
    }

    // Rechte untere Ecke aller bedienbaren Elemente; Viewports rollen selbst.
    private static void extent(UiNode node, float[] max) {
        if (!node.isVisible()) {
            return;
        }
        if (node.isFocusable() || node instanceof Viewport) {
            max[0] = Math.max(max[0], node.getBounds().right());
            max[1] = Math.max(max[1], node.getBounds().bottom());
        }
        if (!(node instanceof Viewport)) {
            node.getChildren().forEach(child -> extent(child, max));
        }
    }

    // Neu fokussierte Elemente außerhalb des Bildes werden hereingerollt.
    private void followFocus(float w, float h) {
        UiNode focus = focused(root);
        if (focus == panFocus) {
            return;
        }
        panFocus = focus;
        if (focus == null) {
            return;
        }
        Rect2f b = focus.getBounds();
        panX = Math.max(Math.min(panX, b.x() - originX), b.right() - originX - w);
        panY = Math.max(Math.min(panY, b.y() - originY), b.bottom() - originY - h);
    }

    private static UiNode focused(UiNode node) {
        if (node.isFocused()) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode hit = focused(child);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    /**
     * Liefert die Layoutrichtung dieses Screens ({@code #2634}).
     *
     * @return {@link UiLayoutDirection#LTR} (Standard) oder {@link UiLayoutDirection#RTL}
     */
    public UiLayoutDirection getLayoutDirection() {
        return layoutDirection;
    }

    /**
     * Setzt die Layoutrichtung; wirksam ab dem nächsten {@link #layout(float, float)} ({@code #2634}).
     *
     * @param layoutDirection neue Richtung ({@code null} wird als {@link UiLayoutDirection#LTR} behandelt)
     * @return {@code this}
     */
    public Screen setLayoutDirection(UiLayoutDirection layoutDirection) {
        this.layoutDirection = layoutDirection != null ? layoutDirection : UiLayoutDirection.LTR;
        return this;
    }

    /**
     * Advances timers and root UI animations.
     *
     * @param dt delta time in seconds
     */
    public void update(double dt) {
        if (!visible) {
            return;
        }
        for (int i = 0; i < timers.size(); i++) {
            ScreenTimer timer = timers.get(i);
            timer.update(dt);
        }
        timers.removeIf(ScreenTimer::isFinished);
        for (int i = 0; i < bindings.size(); i++) {
            bindings.get(i).run();
        }
        if (root != null) {
            root.update(dt);
        }
        if (springTransitions != null) {
            springTransitions.update(dt);
        }
        for (int i = 0; i < animators.size(); i++) {
            animators.get(i).accept(dt);
        }
    }

    /**
     * Registriert eine Datenbindung, die vor jedem Widget-Update ausgeführt wird ({@code #1829}).
     *
     * @param refresh liest den State und aktualisiert das Widget nur bei Änderung
     */
    void addBinding(Runnable refresh) {
        bindings.add(refresh);
    }

    /** Registriert eine verzögerte Bindung, die vor einem Submit geliefert werden muss. */
    void addFlush(Runnable flush) {
        flushes.add(flush);
    }

    /** Registriert ein validiertes Formularfeld; {@code sync} gleicht Kette und Widget ab. */
    void addFormField(String id, FieldValidatorChain chain, Runnable sync) {
        fields.add(chain);
        fieldSyncs.add(sync);
        if (id != null) {
            validators.put(id, chain);
        }
    }

    /**
     * Regelkette eines validierten Eingabefelds ({@code #1858}), etwa für Eindeutigkeits- oder asynchrone Regeln.
     *
     * @param inputId {@code id} des Eingabefelds
     * @return Kette oder {@code null}
     */
    public FieldValidatorChain getValidator(String inputId) {
        return validators.get(inputId);
    }

    /**
     * Liefert ausstehende Bindungen aus, prüft alle Formularfelder und sagt, ob abgeschickt werden darf.
     *
     * @return {@code true}, wenn jedes Feld gültig und keine Prüfung offen ist
     */
    public boolean trySubmit() {
        flushes.forEach(Runnable::run);
        fieldSyncs.forEach(Runnable::run);
        return fields.stream().allMatch(FieldValidatorChain::canSubmit);
    }

    /**
     * Legt den Abspieler einer {@code keyframes}-Timeline unter ihrem Namen ab.
     *
     * @param id     Name
     * @param player Abspieler
     */
    void addKeyframePlayer(String id, AnimationTrack.Player player) {
        keyframePlayers.put(id, player);
    }

    /**
     * Abspieler einer {@code keyframes}-Timeline: Pause, Richtung, Tempo und die nicht automatisch angewandten
     * Werte ({@code scale}, {@code translate}, {@code rotate}, {@code color}).
     *
     * @param id Name
     * @return Abspieler oder {@code null}
     */
    public AnimationTrack.Player getKeyframePlayer(String id) {
        return keyframePlayers.get(id);
    }

    /**
     * Registriert eine Animation, die nach dem Widget-Update mit {@code dt} fortgeschrieben wird.
     *
     * @param animator Fortschreibung in Spielzeit
     */
    public void addAnimator(DoubleConsumer animator) {
        animators.add(Objects.requireNonNull(animator, "animator"));
    }

    /**
     * Liefert die Federphysik-Transitions dieses Screens ({@code #1826}) und legt sie bei Bedarf an; sie werden
     * in {@link #update(double)} fortgeschrieben.
     *
     * @return Transition-Engine des Screens
     */
    public SpringTransitionEngine getSpringTransitions() {
        if (springTransitions == null) {
            springTransitions = new SpringTransitionEngine();
            springTransitions.setOvershootAllowed(springOvershootAllowed);
        }
        return springTransitions;
    }

    /** Übernimmt die Bewegungs-Präferenz für vorhandene und spätere Federn ({@code #1911}). */
    void setSpringOvershootAllowed(boolean allowed) {
        springOvershootAllowed = allowed;
        if (springTransitions != null) {
            springTransitions.setOvershootAllowed(allowed);
        }
    }

    /**
     * Renders this screen if visible.
     *
     * @param pipeline       2D render pipeline
     * @param fontManager    font manager
     * @param textureManager texture manager
     * @param elapsedSeconds total elapsed clock seconds
     */
    public void render(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (visible && root != null) {
            boolean transform = framed() && pipeline != null;
            if (transform) {
                pipeline.pushUiTransform(uiScale(), shiftX(), shiftY());
            }
            try {
                root.render(pipeline, fontManager, textureManager, elapsedSeconds);
            } finally {
                if (transform) {
                    pipeline.popUiTransform();
                }
            }
        }
    }

    /**
     * Registers a key binding with no required modifier mask.
     *
     * @param glfwKey GLFW key code
     * @param action  action callback
     * @return {@code this}
     */
    public Screen addKeyBinding(int glfwKey, Runnable action) {
        return addKeyBinding(glfwKey, 0, action);
    }

    /**
     * Registers a key binding with an explicit modifier bitmask.
     *
     * @param glfwKey          GLFW key code
     * @param requiredModsMask required modifier bitmask
     * @param action           action callback
     * @return {@code this}
     */
    public Screen addKeyBinding(int glfwKey, int requiredModsMask, Runnable action) {
        keyBindings.add(new KeyBinding(glfwKey, requiredModsMask, Objects.requireNonNull(action)));
        return this;
    }

    /**
     * Registers a periodic or one-shot timer on this screen.
     *
     * @param intervalSeconds trigger interval in seconds
     * @param repeat          whether to repeat
     * @param action          callback action
     * @return {@code this}
     */
    public Screen addTimer(double intervalSeconds, boolean repeat, Runnable action) {
        timers.add(new ScreenTimer(intervalSeconds, repeat, action));
        return this;
    }

    /**
     * Dispatches matching key bindings for the given GLFW key event.
     *
     * @param key  GLFW key code
     * @param mods active GLFW modifier flags
     * @return {@code true} if a binding matched and ran
     */
    public boolean triggerKeyBindings(int key, int mods) {
        for (KeyBinding kb : List.copyOf(keyBindings)) {
            boolean modsOk = kb.requiredModsMask() == 0
                    || (mods & kb.requiredModsMask()) == kb.requiredModsMask();
            if (kb.glfwKey() == key && modsOk) {
                kb.action().run();
                return true;
            }
        }
        return false;
    }

    /**
     * Returns an unmodifiable view of registered key bindings.
     *
     * @return list of key bindings
     */
    public List<KeyBinding> getKeyBindings() {
        return Collections.unmodifiableList(keyBindings);
    }

    /**
     * Returns the canonical screen name.
     *
     * @return screen name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the screen Z-order.
     *
     * @return Z-order
     */
    public int getZOrder() {
        return zOrder;
    }

    /**
     * Sets the screen Z-order.
     *
     * @param zOrder Z-order layer value
     * @return {@code this}
     */
    public Screen setZOrder(int zOrder) {
        this.zOrder = zOrder;
        return this;
    }

    /**
     * Returns whether this screen is modal.
     *
     * @return {@code true} if modal
     */
    public boolean isModal() {
        return modal;
    }

    /**
     * Sets whether this screen is modal.
     *
     * @param modal modal flag
     * @return {@code this}
     */
    public Screen setModal(boolean modal) {
        this.modal = modal;
        return this;
    }

    /**
     * Returns whether this screen is visible.
     *
     * @return {@code true} if visible
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * Sets screen visibility.
     *
     * @param visible visibility flag
     * @return {@code this}
     */
    public Screen setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }

    /**
     * Returns the root UI node.
     *
     * @return root node (nullable)
     */
    public UiNode getRoot() {
        return root;
    }

    /**
     * Sets the root UI node.
     *
     * @param root root node
     * @return {@code this}
     */
    public Screen setRoot(UiNode root) {
        this.root = root;
        return this;
    }

    /**
     * Returns the configured fade show/hide duration in seconds ({@code 0.0} means instant).
     *
     * @return transition duration in seconds
     */
    public double getTransitionDurationSeconds() {
        return transitionDurationSeconds;
    }

    /**
     * Sets the fade show/hide duration in seconds ({@code <= 0} disables animation).
     *
     * @param seconds transition duration in seconds
     * @return {@code this}
     */
    public Screen setTransitionDurationSeconds(double seconds) {
        this.transitionDurationSeconds = Double.isFinite(seconds) ? Math.max(0.0, seconds) : 0.0;
        return this;
    }

    /**
     * Returns whether this screen is currently animating a show or hide transition.
     *
     * @return {@code true} if transitioning
     */
    public boolean isTransitioning() {
        return transitionState != TransitionState.IDLE;
    }

    /**
     * Returns whether this screen is currently fading out before hiding.
     *
     * @return {@code true} when fading out
     */
    public boolean isHidingTransition() {
        return transitionState == TransitionState.HIDING;
    }

    void clearTransition() {
        this.transitionState = TransitionState.IDLE;
        this.transitionElapsed = 0.0;
        this.transitionStartAlpha = 1.0f;
    }

    void beginShowTransition() {
        float currentAlpha = (visible && root != null) ? root.getAlpha() : 0.0f;
        this.transitionStartAlpha = Math.max(0.0f, Math.min(1.0f, currentAlpha));
        this.transitionElapsed = 0.0;
        this.transitionState = TransitionState.SHOWING;
        this.visible = true;
        if (root != null) {
            root.setAlpha(this.transitionStartAlpha);
        }
    }

    void beginHideTransition() {
        float currentAlpha = (root != null) ? root.getAlpha() : 1.0f;
        this.transitionStartAlpha = Math.max(0.05f, Math.min(1.0f, currentAlpha));
        this.transitionElapsed = 0.0;
        this.transitionState = TransitionState.HIDING;
        this.visible = true;
        if (root != null) {
            root.setAlpha(this.transitionStartAlpha);
        }
    }

    boolean advanceTransition(double dt) {
        if (transitionState == TransitionState.IDLE) {
            return false;
        }
        if (transitionDurationSeconds <= 0.0) {
            boolean wasHiding = transitionState == TransitionState.HIDING;
            transitionState = TransitionState.IDLE;
            if (root != null) {
                root.setAlpha(wasHiding ? 0.0f : 1.0f);
            }
            return wasHiding;
        }
        transitionElapsed += Math.max(0.0, dt);
        float progress = (float) Math.min(1.0, transitionElapsed / transitionDurationSeconds);
        if (transitionState == TransitionState.SHOWING) {
            float alpha = transitionStartAlpha + (1.0f - transitionStartAlpha) * progress;
            if (root != null) {
                root.setAlpha(alpha);
            }
            if (progress >= 1.0f) {
                transitionState = TransitionState.IDLE;
            }
            return false;
        }
        float alpha = transitionStartAlpha * (1.0f - progress);
        if (root != null) {
            root.setAlpha(alpha);
        }
        if (progress >= 1.0f) {
            transitionState = TransitionState.IDLE;
            return true;
        }
        return false;
    }
}
