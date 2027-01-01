package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Eingabeverlauf wie im Trainingsmodus ({@code #2454}): je Zustand ein Eintrag mit Dauer in Ticks, höchstens 120.
 * Gehaltene Eingaben erzeugen keine neuen Objekte.
 */
public class InputHistoryOverlay extends UiNode {

    /** Größte Zahl der Einträge. */
    public static final int MAX_ENTRIES = 120;

    private static final float LINE_HEIGHT = 22.0f;

    private final String[] symbols = new String[MAX_ENTRIES];
    private final int[] ticks = new int[MAX_ENTRIES];
    private int newest = -1;
    private int size;

    /** Erzeugt einen leeren Verlauf. */
    public InputHistoryOverlay() {
    }

    /**
     * Einmal pro Tick aufrufen.
     *
     * @param symbol gehaltene Eingabe, etwa {@code "↓"}; leer für keine
     */
    public void tick(String symbol) {
        if (newest >= 0 && symbols[newest].equals(symbol)) {
            ticks[newest]++;
            return;
        }
        newest = (newest + 1) % MAX_ENTRIES;
        symbols[newest] = symbol;
        ticks[newest] = 1;
        size = Math.min(MAX_ENTRIES, size + 1);
    }

    /**
     * Liefert die Zeilen, neueste zuerst.
     *
     * @return Texte wie {@code [↓ 20]}
     */
    public List<String> lines() {
        List<String> lines = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            lines.add(line(i));
        }
        return lines;
    }

    private String line(int age) {
        int index = Math.floorMod(newest - age, MAX_ENTRIES);
        return "[" + symbols[index] + " " + ticks[index] + "]";
    }

    @Override
    protected boolean isInteractive() {
        return false;
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        for (int i = 0; i < size && (i + 1) * LINE_HEIGHT <= b.height(); i++) {
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, line(i),
                    b.x(), b.y() + i * LINE_HEIGHT, 18.0f, ThemePalette.TEXT_PRIMARY, false);
        }
    }
}
