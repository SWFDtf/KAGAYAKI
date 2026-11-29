package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Virtuelle Kamera für den {@link CameraBrain} ({@code #1627}): ein benannter Kamerazustand mit Priorität.
 *
 * <p>Die Kamera rendert nicht selbst; der {@link CameraBrain} wählt unter allen aktivierten Kameras die mit der
 * höchsten Priorität und überblendet bei einem Wechsel. Zustand und Priorität dürfen sich jederzeit ändern
 * (z. B. eine Verfolgerkamera, die ihre Position jeden Tick nachführt).</p>
 */
public final class VirtualCamera {

    /**
     * Kamerazustand.
     *
     * @param position      Weltposition
     * @param rotation      Orientierung (Kamera blickt entlang lokal {@code -z}, oben = lokal {@code +y})
     * @param fovDegrees    vertikales Sichtfeld in Grad
     * @param focusDistance Fokusdistanz der Tiefenunschärfe
     * @param aperture      Blendenzahl (f-Stop) der Tiefenunschärfe
     */
    public record State(Vec3 position, Quat rotation, double fovDegrees, double focusDistance, double aperture) {

        /**
         * Validiert den Zustand.
         *
         * @param position      Weltposition
         * @param rotation      Orientierung
         * @param fovDegrees    Sichtfeld
         * @param focusDistance Fokusdistanz
         * @param aperture      Blendenzahl
         * @throws IllegalArgumentException bei Sichtfeld außerhalb {@code (0, 180)} oder nicht positiver DoF
         */
        public State {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(rotation, "rotation");
            if (!(fovDegrees > 0.0 && fovDegrees < 180.0) || !(focusDistance > 0.0) || !(aperture > 0.0)) {
                throw new IllegalArgumentException("Ungültiger Kamerazustand");
            }
        }

        /**
         * Interpoliert deterministisch zu einem Zielzustand: Position, Sichtfeld und DoF linear, Rotation per
         * normalisierter Quaternion-Interpolation entlang des kürzeren Bogens.
         *
         * @param target Zielzustand
         * @param t      Gewicht {@code 0..1}
         * @return Zwischenzustand
         */
        public State blend(State target, double t) {
            return new State(position.lerp(target.position, t), rotation.nlerp(target.rotation, t),
                    fovDegrees + (target.fovDegrees - fovDegrees) * t,
                    focusDistance + (target.focusDistance - focusDistance) * t,
                    aperture + (target.aperture - aperture) * t);
        }
    }

    private final String name;
    private int priority;
    private boolean enabled = true;
    private State state;
    private long activationStamp;

    /**
     * Erzeugt eine virtuelle Kamera.
     *
     * @param name     eindeutiger Name
     * @param priority Priorität (höher gewinnt)
     * @param state    Anfangszustand
     */
    public VirtualCamera(String name, int priority, State state) {
        this.name = Objects.requireNonNull(name, "name");
        this.priority = priority;
        this.state = Objects.requireNonNull(state, "state");
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die Priorität.
     *
     * @return Priorität
     */
    public int priority() {
        return priority;
    }

    /**
     * Setzt die Priorität; bei Gleichstand gewinnt die zuletzt angehobene bzw. aktivierte Kamera.
     *
     * @param newPriority neue Priorität
     */
    public void setPriority(int newPriority) {
        this.priority = newPriority;
    }

    /**
     * Gibt an, ob die Kamera am Auswahlverfahren teilnimmt.
     *
     * @return {@code true}, wenn aktiviert
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Aktiviert oder deaktiviert die Kamera.
     *
     * @param value neuer Zustand
     */
    public void setEnabled(boolean value) {
        this.enabled = value;
    }

    /**
     * Liefert den aktuellen Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Setzt den Zustand.
     *
     * @param newState neuer Zustand
     */
    public void setState(State newState) {
        this.state = Objects.requireNonNull(newState, "newState");
    }

    long activationStamp() {
        return activationStamp;
    }

    void setActivationStamp(long stamp) {
        this.activationStamp = stamp;
    }
}
