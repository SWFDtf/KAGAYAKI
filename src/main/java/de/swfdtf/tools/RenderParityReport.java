package de.swfdtf.tools;

import java.util.List;

/**
 * Render-Paritätsbericht ({@code #5510}): vergleicht Pixelpuffer eines Backends mit einem Referenzbild und
 * erzeugt einen HTML-Bericht, in dem abweichende Backends rot markiert sind.
 *
 * <p>Pixel werden als ARGB-{@code int}-Arrays verglichen, also ohne {@code javax.imageio}. Eine Abweichung
 * liegt vor, wenn ein Pixel in einem Kanal um mehr als die Toleranz vom Referenzwert abweicht.</p>
 *
 * <p>Die Klasse liefert nur den Vergleich und den Bericht. Die Screenshots aller Backends in CI und ein
 * echter GLES-Lauf sind hier nicht enthalten; das Akzeptanzkriterium braucht diese Eingaben.</p>
 */
public final class RenderParityReport {

    /**
     * Vergleichsergebnis eines Backends.
     *
     * @param backend         Name des Backends, z. B. {@code gl33}
     * @param differingPixels Anzahl Pixel über der Toleranz
     * @param maxChannelDelta größte Kanalabweichung über alle Pixel
     */
    public record Result(String backend, long differingPixels, int maxChannelDelta) {

        /**
         * Gibt an, ob das Backend vom Referenzbild abweicht.
         *
         * @return {@code true}, wenn mindestens ein Pixel über der Toleranz liegt
         */
        public boolean deviating() {
            return differingPixels > 0;
        }
    }

    private RenderParityReport() {
    }

    /**
     * Vergleicht den Pixelpuffer eines Backends mit der Referenz.
     *
     * @param backend   Name des Backends
     * @param reference Referenz-Pixel im ARGB-Format
     * @param actual    Pixel des Backends, gleiche Länge wie die Referenz
     * @param tolerance größte erlaubte Kanalabweichung je Pixel (0 bis 255)
     * @return Vergleichsergebnis
     * @throws IllegalArgumentException wenn die Längen nicht übereinstimmen oder die Toleranz außerhalb liegt
     */
    public static Result compare(String backend, int[] reference, int[] actual, int tolerance) {
        if (reference.length != actual.length) {
            throw new IllegalArgumentException("Pixelanzahl unterscheidet sich: "
                    + reference.length + " gegen " + actual.length);
        }
        if (tolerance < 0 || tolerance > 255) {
            throw new IllegalArgumentException("Toleranz muss zwischen 0 und 255 liegen: " + tolerance);
        }
        long differing = 0;
        int maxDelta = 0;
        for (int i = 0; i < reference.length; i++) {
            int pixelDelta = maxChannelDelta(reference[i], actual[i]);
            if (pixelDelta > maxDelta) {
                maxDelta = pixelDelta;
            }
            if (pixelDelta > tolerance) {
                differing++;
            }
        }
        return new Result(backend, differing, maxDelta);
    }

    /**
     * Erzeugt den HTML-Bericht.
     *
     * @param results Vergleichsergebnisse aller Backends
     * @return vollständiges HTML-Dokument; abweichende Zeilen tragen die Klasse {@code fail} (rot)
     */
    public static String toHtml(List<Result> results) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html lang=\"de\"><head><meta charset=\"utf-8\">")
                .append("<title>Render-Parität</title>")
                .append("<style>tr.fail td{background:#ffd6d6;color:#8b0000;font-weight:bold}")
                .append("tr.pass td{background:#e3f7e3}td,th{padding:4px 10px;border:1px solid #999}")
                .append("</style></head><body>\n<h1>Render-Parität</h1>\n<table>\n")
                .append("<tr><th>Backend</th><th>Abweichende Pixel</th><th>Max. Kanalabweichung</th>")
                .append("<th>Status</th></tr>\n");
        for (Result result : results) {
            boolean deviating = result.deviating();
            html.append("<tr class=\"").append(deviating ? "fail" : "pass").append("\"><td>")
                    .append(escape(result.backend())).append("</td><td>")
                    .append(result.differingPixels()).append("</td><td>")
                    .append(result.maxChannelDelta()).append("</td><td>")
                    .append(deviating ? "ABWEICHUNG" : "OK").append("</td></tr>\n");
        }
        return html.append("</table>\n</body></html>\n").toString();
    }

    private static int maxChannelDelta(int a, int b) {
        int max = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int delta = Math.abs(((a >>> shift) & 0xFF) - ((b >>> shift) & 0xFF));
            if (delta > max) {
                max = delta;
            }
        }
        return max;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
