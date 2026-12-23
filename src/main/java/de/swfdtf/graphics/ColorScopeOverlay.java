package de.swfdtf.graphics;

/**
 * Vektorskop- und Parade-Auswertung für Color-Grading (#1571), CPU-Referenz.
 *
 * <p>Erzeugt aus einem Bild die RGB-Parade als Histogramm je Kanal (256 Stufen) und das Vektorskop als
 * Dichte-Matrix über (Cb, Cr) nach ITU-R BT.601. Die Matrix kann später als Overlay im Studio gezeichnet werden.
 * Das Zeichnen selbst ist noch nicht umgesetzt.</p>
 */
public final class ColorScopeOverlay {

    private ColorScopeOverlay() {
    }

    /**
     * Ergebnis einer Auswertung.
     *
     * @param parade     je Kanal (R, G, B) die Anzahl Pixel pro Wert 0 bis 255
     * @param vectorscope Anzahl Pixel je Chroma-Zelle, indiziert als {@code [cb][cr]} mit Werten 0 bis 255
     */
    public record Scopes(int[][] parade, int[][] vectorscope) {
    }

    /**
     * Wertet ein Bild für Parade und Vektorskop aus.
     *
     * @param argb Pixel als ARGB
     * @return Histogramme und Vektorskop
     */
    public static Scopes analyze(int[] argb) {
        int[][] parade = new int[3][256];
        int[][] vector = new int[256][256];
        for (int p : argb) {
            int r = (p >>> 16) & 0xFF;
            int g = (p >>> 8) & 0xFF;
            int b = p & 0xFF;
            parade[0][r]++;
            parade[1][g]++;
            parade[2][b]++;
            int cb = clamp(128 + (-0.168736 * r - 0.331264 * g + 0.5 * b));
            int cr = clamp(128 + (0.5 * r - 0.418688 * g - 0.081312 * b));
            vector[cb][cr]++;
        }
        return new Scopes(parade, vector);
    }

    /**
     * Begrenzt einen Chroma-Wert auf 0 bis 255.
     *
     * @param value Wert
     * @return gerundeter, begrenzter Index
     */
    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, Math.round(value)));
    }
}
