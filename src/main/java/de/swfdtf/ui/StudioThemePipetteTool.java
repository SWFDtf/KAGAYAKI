package de.swfdtf.ui;

import de.swfdtf.graphics.FramebufferProbe;
import de.swfdtf.graphics.SceneLayer;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Pipette mit Kontrastprüfung für das Studio ({@code #1973}): scharfgestellt liegt sie unsichtbar über der Vorschau,
 * der nächste Klick wählt das Pixel, und der Render-Schritt meldet dessen Kontrast zur gewählten Textfarbe nach WCAG
 * für normalen Text (AA ab 4,5 : 1, AAA ab 7 : 1).
 */
public final class StudioThemePipetteTool extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "theme_pipette";

    /**
     * Messung.
     *
     * @param background Farbe des Pixels als {@code #rrggbb}
     * @param text       Textfarbe
     * @param ratio      Kontrastverhältnis
     */
    public record Result(String background, String text, double ratio) {

        /**
         * WCAG AA.
         *
         * @return bestanden
         */
        public boolean aa() {
            return ratio >= 4.5;
        }

        /**
         * WCAG AAA.
         *
         * @return bestanden
         */
        public boolean aaa() {
            return ratio >= 7.0;
        }

        /**
         * Zeile für die Anzeige.
         *
         * @return Text
         */
        public String message() {
            return String.format(Locale.ROOT, "%s auf %s: %.2f:1 · AA %s · AAA %s", text, background, ratio,
                    aa() ? "Pass" : "Fail", aaa() ? "Pass" : "Fail");
        }
    }

    private final ScreenManager screens;
    private String textColor = ThemePalette.TEXT_PRIMARY;
    private Consumer<Result> listener = result -> { };
    private float pickX = -1.0f;
    private float pickY = -1.0f;

    /**
     * Erzeugt das Werkzeug.
     *
     * @param screens Screen-Stapel des Spiels
     */
    public StudioThemePipetteTool(ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR + 2, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        keepUnscaled();
        setRoot(new UiNode() {
            @Override
            protected boolean onMouseDown(float lx, float ly, int button) {
                if (button == 0) {
                    pickX = lx;
                    pickY = ly;
                }
                screens.hideScreenImmediate(SCREEN_NAME);
                return true;
            }
        });
        setVisible(false);
    }

    /**
     * Stellt die Pipette scharf.
     *
     * @param hex      Textfarbe {@code #rrggbb}
     * @param onResult Empfänger der Messung
     * @throws IllegalArgumentException wenn die Farbe ungültig ist
     */
    public void arm(String hex, Consumer<Result> onResult) {
        ThemeContrastChecker.ratio(hex, hex);
        this.textColor = hex;
        this.listener = Objects.requireNonNull(onResult, "onResult");
        screens.showScreen(this);
    }

    /**
     * Ob ein Klick auf seine Messung wartet.
     *
     * @return wartet
     */
    public boolean pending() {
        return pickX >= 0.0f;
    }

    /**
     * Wertet den Klick auf dem fertigen Bild aus.
     *
     * @param rgba          RGBA8, obere Zeile zuerst
     * @param width         Bildbreite
     * @param height        Bildhöhe
     * @param logicalWidth  Canvas-Breite
     */
    public void sample(byte[] rgba, int width, int height, int logicalWidth) {
        int[] rgb = FramebufferProbe.sampleRgb(rgba, width, height, pickX, pickY,
                width / (float) logicalWidth);
        pickX = -1.0f;
        String background = FramebufferProbe.toHex(rgb);
        listener.accept(new Result(background, textColor, ThemeContrastChecker.ratio(background, textColor)));
    }
}
