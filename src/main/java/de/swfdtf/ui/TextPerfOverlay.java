package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextPerfStats;

import java.util.Locale;

/**
 * Live-Werte der Text-Pipeline ({@code #2757}, Studio, {@code Shift+P}). Das eigene Textfeld wird nur alle
 * 250 ms neu gesetzt, damit die Anzeige die Messung wenig stört.
 */
public final class TextPerfOverlay extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "text_perf";

    private final TextWidget report = new TextWidget("");
    private double age;

    /** Erzeugt das Overlay. */
    public TextPerfOverlay() {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, false);
        report.setFontSize(16.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        Frame card = new Frame();
        card.setBackgroundColorHex(ThemePalette.PANEL_SURFACE).setPadding(12.0f);
        card.addChild(report);
        Fixed root = new Fixed();
        root.addChildAt(card, 40.0f, 40.0f, 420.0f, 170.0f);
        setRoot(root);
        setVisible(false);
    }

    @Override
    public void update(double dt) {
        TextPerfStats.Frame frame = TextPerfStats.endFrame();
        age += dt;
        if (age >= 0.25) {
            age = 0.0;
            show(frame, TextPerfStats.uploadsPerSecond(System.nanoTime()));
        }
        super.update(dt);
    }

    void show(TextPerfStats.Frame frame, int uploads) {
        report.setText(String.format(Locale.ROOT, "Shaping %d µs (%d Texte)%nUmbruch %d µs%nAtlas-Upload %d µs (%d/s)%n"
                        + "Zeichnen %d µs%s", frame.shapingMicros(), frame.layouts(),
                frame.breakingMicros(), frame.uploadMicros(),
                uploads, frame.rasterMicros(),
                uploads > TextPerfStats.THRASHING_UPLOADS ? "\nWARNUNG: Atlas-Thrashing" : ""));
    }

    String reportText() {
        return report.getText();
    }
}
