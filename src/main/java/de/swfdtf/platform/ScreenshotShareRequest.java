package de.swfdtf.platform;

import java.util.Arrays;
import java.util.Objects;

/**
 * Teilen-Auftrag für einen Screenshot als PNG-Anhang ({@code #5578}).
 *
 * <p>Prüft Dateiname und PNG-Signatur. Das eigentliche Share-Sheet (Android-Intent, Web Share API) liefert die
 * jeweilige Plattform über {@link ShareSheet}; diese Klasse enthält keine plattformspezifische Anbindung.
 */
public final class ScreenshotShareRequest {

    /** MIME-Typ des Anhangs. */
    public static final String MIME_TYPE = "image/png";

    private static final byte[] PNG_SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
    };

    private final String fileName;
    private final byte[] png;

    /** Native oder webbasierte Anzeige des Teilen-Menüs. */
    public interface ShareSheet {

        /**
         * Öffnet das Teilen-Menü mit dem Anhang.
         *
         * @param request Teilen-Auftrag
         */
        void present(ScreenshotShareRequest request);
    }

    private ScreenshotShareRequest(String fileName, byte[] png) {
        this.fileName = fileName;
        this.png = png;
    }

    /**
     * Erzeugt den Auftrag.
     *
     * @param fileName Dateiname, muss auf {@code .png} enden und darf keinen Pfad enthalten
     * @param png PNG-Daten, beginnend mit der PNG-Signatur
     * @return Teilen-Auftrag
     * @throws IllegalArgumentException bei ungültigem Dateinamen oder fehlender PNG-Signatur
     */
    public static ScreenshotShareRequest of(String fileName, byte[] png) {
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(png, "png");
        if (fileName.isEmpty() || fileName.length() > 128 || !fileName.endsWith(".png")
                || fileName.contains("/") || fileName.contains("\\")) {
            throw new IllegalArgumentException("Ungültiger PNG-Dateiname: " + fileName);
        }
        if (png.length < PNG_SIGNATURE.length
                || !Arrays.equals(Arrays.copyOf(png, PNG_SIGNATURE.length), PNG_SIGNATURE)) {
            throw new IllegalArgumentException("Daten sind kein PNG (Signatur fehlt)");
        }
        return new ScreenshotShareRequest(fileName, png.clone());
    }

    /**
     * Liefert den Dateinamen.
     *
     * @return Dateiname
     */
    public String fileName() {
        return fileName;
    }

    /**
     * Liefert eine Kopie der PNG-Daten.
     *
     * @return PNG-Daten
     */
    public byte[] png() {
        return png.clone();
    }

    /**
     * Übergibt den Auftrag an das Teilen-Menü.
     *
     * @param sheet Teilen-Menü
     */
    public void shareVia(ShareSheet sheet) {
        sheet.present(this);
    }
}
