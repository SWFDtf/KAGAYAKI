package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/**
 * Abgeschottete Fläche für eingebettete Minispiele ({@code #1983}). Solange eines läuft, ist sie modal, der Dialog
 * steht, und Tasten und Klicks erreichen nur die hier angemeldeten Empfänger. {@link #finish()}, Escape
 * ({@link #abort()}) und jedes Ausblenden räumen alle Empfänger und Aufräum-Aufgaben ab.
 */
public final class MinigameOverlayContainer extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "minigame";

    /** Zeichenfläche innerhalb der Leinwand. */
    public static final Rect2f AREA = new Rect2f(360.0f, 140.0f, 1200.0f, 800.0f);

    /** Ein Minispiel. */
    public interface Minigame {
        /**
         * Meldet Empfänger an.
         *
         * @param sandbox Fläche
         */
        void start(MinigameOverlayContainer sandbox);

        /**
         * Ein Zeitschritt.
         *
         * @param dt Sekunden
         */
        default void update(double dt) {
        }

        /**
         * Zeichnet in {@link MinigameOverlayContainer#AREA}.
         *
         * @param pipeline Pipeline
         * @param fonts    Schriften
         * @param textures Texturen
         */
        default void draw(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures) {
        }
    }

    private final ScreenManager screens;
    private final Runnable pause;
    private final Runnable resume;
    private final List<IntConsumer> keys = new ArrayList<>();
    private final List<BiConsumer<Float, Float>> clicks = new ArrayList<>();
    private final List<Runnable> cleanups = new ArrayList<>();
    private Minigame game;

    /**
     * Erzeugt die Fläche.
     *
     * @param screens Screen-Stapel
     * @param pause   hält den Dialog an
     * @param resume  lässt ihn weiterlaufen
     */
    public MinigameOverlayContainer(ScreenManager screens, Runnable pause, Runnable resume) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL - 1, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.pause = Objects.requireNonNull(pause, "pause");
        this.resume = Objects.requireNonNull(resume, "resume");
        setRoot(new Surface());
        setVisible(false);
    }

    /**
     * Startet ein Minispiel.
     *
     * @param next Minispiel
     * @throws IllegalStateException wenn schon eines läuft
     */
    public void start(Minigame next) {
        if (game != null) {
            throw new IllegalStateException("a minigame is already running");
        }
        game = Objects.requireNonNull(next, "next");
        pause.run();
        screens.showScreen(this);
        next.start(this);
    }

    /**
     * Tastendrücke empfangen.
     *
     * @param listener Empfänger des GLFW-Codes
     */
    public void onKey(IntConsumer listener) {
        keys.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Linksklicks auf die Fläche empfangen.
     *
     * @param listener Empfänger der Koordinaten
     */
    public void onClick(BiConsumer<Float, Float> listener) {
        clicks.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Aufgabe für das Ende, z. B. um einen Empfänger bei einem anderen Dienst abzumelden.
     *
     * @param cleanup Aufgabe
     */
    public void addCleanup(Runnable cleanup) {
        cleanups.add(Objects.requireNonNull(cleanup, "cleanup"));
    }

    /** Beendet das Minispiel nach Abschluss. */
    public void finish() {
        release();
        screens.hideScreenImmediate(SCREEN_NAME);
    }

    /** Bricht das Minispiel ab. */
    public void abort() {
        finish();
    }

    /**
     * Ob ein Minispiel läuft.
     *
     * @return ob eines läuft
     */
    public boolean running() {
        return game != null;
    }

    /**
     * Zahl der angemeldeten Empfänger und Aufgaben.
     *
     * @return Zahl
     */
    public int listenerCount() {
        return keys.size() + clicks.size() + cleanups.size();
    }

    @Override
    public void onHide() {
        release();
    }

    @Override
    public void update(double dt) {
        if (game != null) {
            game.update(dt);
        }
        super.update(dt);
    }

    @Override
    public boolean triggerKeyBindings(int key, int mods) {
        if (game == null) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            abort();
        } else {
            List.copyOf(keys).forEach(listener -> listener.accept(key));
        }
        return true;
    }

    private void release() {
        if (game == null) {
            return;
        }
        game = null;
        keys.clear();
        clicks.clear();
        List<Runnable> pending = List.copyOf(cleanups);
        cleanups.clear();
        try {
            pending.forEach(Runnable::run);
        } finally {
            resume.run();
        }
    }

    private final class Surface extends UiNode {
        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button == 0 && AREA.contains(lx, ly)) {
                List.copyOf(clicks).forEach(listener -> listener.accept(lx, ly));
            }
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            OverlayPaint.fill(pipeline, getBounds(), ThemePalette.CANVAS_BG, 0.6f);
            OverlayPaint.fill(pipeline, AREA, ThemePalette.PANEL_SURFACE, 1.0f);
            if (game != null) {
                game.draw(pipeline, fonts, textures);
            }
        }
    }
}
