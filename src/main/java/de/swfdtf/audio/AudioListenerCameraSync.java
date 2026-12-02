package de.swfdtf.audio;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Objects;

/**
 * Synchronisiert den Audio-Listener mit der 3D-Kamera und blendet optional einen Boom-Mic-Anker ({@code #2033}).
 *
 * <p>Die Orientierung wird direkt aus dem Kamera-{@link Quaternionf} abgeleitet (Forward = {@code q · (0,0,-1)},
 * Up = {@code q · (0,1,0)}) und als {@code AL_ORIENTATION}-Paar an {@link AudioEngine#setListenerTransform}
 * übergeben. Da keine Euler-Winkel verwendet werden, kann kein Gimbal-Lock entstehen. Die Hörerposition (Pan-Bezug)
 * ist die Kameraposition; der Distanz-Attenuation-Anker ({@link #attenuationAnchor()}) wird per {@code blend}
 * linear zwischen Kamera ({@code 0}) und Spielfigur ({@code 1}) gemischt ("Boom-Mic").</p>
 */
public final class AudioListenerCameraSync {

    private final AudioEngine engine;
    private final Vector3f forward = new Vector3f(0.0f, 0.0f, -1.0f);
    private final Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f);
    private final Vector3f anchor = new Vector3f();

    /**
     * Erzeugt die Synchronisation.
     *
     * @param engine Audio-Engine, deren Listener gesteuert wird
     */
    public AudioListenerCameraSync(AudioEngine engine) {
        this.engine = Objects.requireNonNull(engine, "engine must not be null");
    }

    /**
     * Überträgt die Kamera ohne Boom-Mic (Attenuation-Anker = Kameraposition).
     *
     * @param cameraPosition Kameraposition
     * @param cameraRotation Kamera-Orientierung
     */
    public void update(Vector3fc cameraPosition, Quaternionfc cameraRotation) {
        update(cameraPosition, cameraRotation, cameraPosition, 0.0f);
    }

    /**
     * Überträgt die Kamera und blendet den Attenuation-Anker.
     *
     * @param cameraPosition    Kameraposition (Pan-Bezug)
     * @param cameraRotation    Kamera-Orientierung (wird normalisiert)
     * @param characterPosition Position der Spielfigur
     * @param blend             Mischung des Attenuation-Ankers, {@code 0} = Kamera, {@code 1} = Spielfigur
     */
    public void update(Vector3fc cameraPosition, Quaternionfc cameraRotation, Vector3fc characterPosition,
                       float blend) {
        Quaternionf q = new Quaternionf(cameraRotation).normalize();
        q.transform(0.0f, 0.0f, -1.0f, forward);
        q.transform(0.0f, 1.0f, 0.0f, up);
        float t = Math.clamp(blend, 0.0f, 1.0f);
        new Vector3f(cameraPosition).lerp(characterPosition, t, anchor);
        engine.setListenerTransform(
                cameraPosition.x(), cameraPosition.y(), cameraPosition.z(),
                forward.x, forward.y, forward.z,
                up.x, up.y, up.z);
    }

    /**
     * Zuletzt übertragene Blickrichtung (Einheitsvektor).
     *
     * @return Forward-Vektor (Kopie)
     */
    public Vector3f forward() {
        return new Vector3f(forward);
    }

    /**
     * Zuletzt übertragene Oben-Richtung (Einheitsvektor).
     *
     * @return Up-Vektor (Kopie)
     */
    public Vector3f up() {
        return new Vector3f(up);
    }

    /**
     * Aktueller Distanz-Attenuation-Anker.
     *
     * @return Ankerposition (Kopie)
     */
    public Vector3f attenuationAnchor() {
        return new Vector3f(anchor);
    }

    /**
     * Abstand einer Quelle zum Attenuation-Anker.
     *
     * @param sourcePosition Quellposition
     * @return Abstand in Metern
     */
    public double attenuationDistance(Vector3fc sourcePosition) {
        return anchor.distance(sourcePosition);
    }

    /**
     * Inverse-Distance-Gain (geklammert) einer Quelle, gemessen am Attenuation-Anker.
     *
     * @param sourcePosition Quellposition
     * @param referenceDist  Referenzabstand ({@code > 0})
     * @param rolloff        Rolloff-Faktor
     * @return linearer Gain in {@code (0, 1]}
     */
    public double attenuationGain(Vector3fc sourcePosition, double referenceDist, double rolloff) {
        double d = Math.max(attenuationDistance(sourcePosition), referenceDist);
        return referenceDist / (referenceDist + rolloff * (d - referenceDist));
    }
}
