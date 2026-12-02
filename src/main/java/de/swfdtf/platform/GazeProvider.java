package de.swfdtf.platform;

import java.util.Optional;

/**
 * SPI für eine Blickverfolgungs-Quelle ({@code #2439}): Tobii Stream Engine, OpenXR
 * {@code XR_EXT_eye_gaze_interaction} oder Webcam-Gaze. Native Adapter implementieren diese Schnittstelle; der
 * {@link GazeTrackingService} wählt den besten verfügbaren Provider und glättet dessen Rohdaten.
 */
public interface GazeProvider extends AutoCloseable {

    /** Art der Quelle; die Reihenfolge der Konstanten ist die Auswahlpriorität (genauester Tracker zuerst). */
    enum Kind {
        /** Tobii Stream Engine (dedizierter Infrarot-Tracker). */
        TOBII_STREAM_ENGINE,
        /** OpenXR-Erweiterung {@code XR_EXT_eye_gaze_interaction} (Headset). */
        OPENXR_EYE_GAZE,
        /** Kamerabasierte Schätzung über eine Webcam. */
        WEBCAM
    }

    /**
     * Liefert die Art der Quelle.
     *
     * @return Art
     */
    Kind kind();

    /**
     * Gibt an, ob die Quelle benutzbar ist (Gerät/Laufzeit vorhanden).
     *
     * @return {@code true}, wenn verfügbar
     */
    boolean isAvailable();

    /**
     * Holt den nächsten wartenden Rohmesspunkt, ohne zu blockieren.
     *
     * @return Messpunkt oder leer, wenn aktuell keiner wartet
     */
    Optional<GazeSample> poll();

    @Override
    void close();
}
