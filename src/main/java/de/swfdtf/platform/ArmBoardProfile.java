package de.swfdtf.platform;

import java.util.Locale;
import java.util.Optional;

/**
 * Qualitätsprofil für Linux-ARM64-Einplatinenrechner wie den Raspberry Pi 5 ({@code #5533}).
 *
 * <p>Wählt anhand der Plattformkennung und der GL-Versionszeichenkette, ob Mesa einen OpenGL-ES-3.1-Kontext
 * liefert. Mit GLES 3.1 gilt das Dialogprofil mit 60 Hz und voller Renderskalierung; ohne GLES 3.1 fällt das Profil
 * auf 30 Hz und 0,67 Renderskalierung zurück. Andere Plattformen erhalten kein Profil.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt 60 FPS im Dialogbetrieb auf einem echten Raspberry Pi 5. Diese Klasse
 * prüft nur die Auswahl aus Kennung und Versionszeichenkette, nicht die gemessene Bildrate.</p>
 */
public final class ArmBoardProfile {

    /** Plattformkennung, unter der Einplatinenrechner laufen. */
    public static final String PLATFORM_ID = "linux-arm64";

    /**
     * Qualitätsvorgabe für einen Einplatinenrechner.
     *
     * @param targetFps   Ziel-Bildrate im Dialogbetrieb
     * @param renderScale Renderskalierung (1,0 = volle Auflösung)
     * @param gles31      {@code true}, wenn der Kontext OpenGL ES 3.1 meldet
     */
    public record Quality(int targetFps, float renderScale, boolean gles31) {
    }

    private ArmBoardProfile() {
    }

    /**
     * Wählt das Qualitätsprofil für einen Einplatinenrechner.
     *
     * @param platformId      Plattformkennung, z. B. {@code linux-arm64}
     * @param glVersionString Wert von {@code GL_VERSION}, z. B. {@code OpenGL ES 3.1 Mesa 24.2}; {@code null} gilt als
     *                        unbekannt
     * @return Profil, oder leer, wenn die Plattform kein Einplatinenrechner ist
     */
    public static Optional<Quality> select(String platformId, String glVersionString) {
        if (!PLATFORM_ID.equals(platformId)) {
            return Optional.empty();
        }
        String version = glVersionString == null ? "" : glVersionString.toUpperCase(Locale.ROOT);
        boolean gles31 = version.contains("OPENGL ES 3.1") || version.contains("OPENGL ES 3.2");
        return Optional.of(gles31 ? new Quality(60, 1.0f, true) : new Quality(30, 0.67f, false));
    }
}
