package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.SceneLayer;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Attract-Modus über dem Hauptmenü ({@code #1962}): nach {@code idleSeconds} ohne Eingabe laufen Folien (Galeriebilder
 * oder Demo-Sätze) durch, bis Maus, Taste oder Gamepad sich rühren. Der Screen ist modal, die weckende Eingabe trifft
 * deshalb nichts darunter.
 */
public final class IdleAttractDemoOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "idle_attract";

    private static final double SLIDE_SECONDS = 4.0;
    private static final float STICK_THRESHOLD = 0.5f;

    /**
     * Eine Folie.
     *
     * @param image Bildpfad oder leer
     * @param text  Zeile darunter oder leer
     */
    public record Slide(String image, String text) {
    }

    private final ScreenManager screens;
    private final double idleSeconds;
    private final UiMediaSupport.PreviewImageNode picture = new UiMediaSupport.PreviewImageNode();
    private final TextWidget caption = UiMediaSupport.createTitleText("", 40.0f);
    private final Supplier<List<Slide>> source;
    private List<Slide> slides = List.of();
    private double idle;
    private double shown;
    private int index;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;

    /**
     * Erzeugt den Attract-Modus.
     *
     * @param screens     Screen-Stapel
     * @param idleSeconds Ruhezeit bis zum Einblenden, größer als null
     * @param source      Folien, bei jedem Einblenden neu gefragt
     */
    public IdleAttractDemoOverlay(ScreenManager screens, double idleSeconds, Supplier<List<Slide>> source) {
        super(SCREEN_NAME, SceneLayer.Z_TOAST - 1, true);
        if (!(idleSeconds > 0.0)) {
            throw new IllegalArgumentException("idleSeconds muss größer als 0 sein: " + idleSeconds);
        }
        this.screens = Objects.requireNonNull(screens, "screens");
        this.idleSeconds = idleSeconds;
        this.source = Objects.requireNonNull(source, "source");
        Frame root = new Frame();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        VBox column = new VBox();
        column.setSpacing(24.0f);
        column.setPadding(360.0f, 160.0f);
        picture.setPreferredSize(1200.0f, 620.0f);
        column.addChild(picture);
        column.addChild(caption);
        root.addChild(column);
        setRoot(root);
        setVisible(false);
    }

    /**
     * Zeile der sichtbaren Folie.
     *
     * @return Text
     */
    public String currentText() {
        return slides.isEmpty() ? "" : slides.get(index).text();
    }

    /**
     * Prüft die Eingaben eines Frames; vor {@link ScreenManager#update} aufrufen, solange sie noch vorliegen.
     *
     * @param input Eingaben
     * @return ob sich etwas gerührt hat
     */
    public boolean activity(InputManager input) {
        double x = input.getWindowMouseX();
        double y = input.getWindowMouseY();
        boolean moved = !Double.isNaN(lastX) && (x != lastX || y != lastY);
        lastX = x;
        lastY = y;
        if (moved || input.getScrollY() != 0.0 || input.getScrollX() != 0.0) {
            return true;
        }
        for (int button = 0; button < InputManager.MOUSE_BUTTON_COUNT; button++) {
            if (input.isMouseButtonDown(button) || input.wasMouseButtonJustPressed(button)) {
                return true;
            }
        }
        for (int key = 32; key < 349; key++) {
            if (input.isKeyDown(key) || input.wasKeyJustPressed(key)) {
                return true;
            }
        }
        for (int button = 0; button < InputManager.GAMEPAD_BUTTON_COUNT; button++) {
            if (input.isGamepadButtonDown(button)) {
                return true;
            }
        }
        // Nur die Sticks: Trigger ruhen bei -1.
        for (int axis = 0; input.isGamepadConnected() && axis < 4; axis++) {
            if (Math.abs(input.getGamepadAxis(axis)) > STICK_THRESHOLD) {
                return true;
            }
        }
        return false;
    }

    /**
     * Führt die Ruhezeit; nach {@link ScreenManager#update} aufrufen.
     *
     * @param dt       Sekunden
     * @param active   Ergebnis von {@link #activity}
     * @param mainMenu ob gerade das Hauptmenü ohne Untermenü offen ist
     */
    public void advance(double dt, boolean active, boolean mainMenu) {
        if (isVisible()) {
            if (active) {
                screens.hideScreenImmediate(SCREEN_NAME);
                idle = 0.0;
                return;
            }
            shown += dt;
            if (shown >= SLIDE_SECONDS && !slides.isEmpty()) {
                show((index + 1) % slides.size());
            }
            return;
        }
        idle = active || !mainMenu ? 0.0 : idle + dt;
        if (idle >= idleSeconds) {
            slides = List.copyOf(source.get());
            if (!slides.isEmpty()) {
                show(0);
                screens.showScreen(this);
            }
        }
    }

    private void show(int slide) {
        index = slide;
        shown = 0.0;
        Slide current = slides.get(slide);
        picture.setVisible(!current.image().isEmpty());
        picture.setAssetPath(current.image());
        caption.setText(current.text());
    }
}
