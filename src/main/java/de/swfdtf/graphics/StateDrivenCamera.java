package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Wählt anhand eines Zustandsautomaten (Charakter, Dialog) eine {@link VirtualCamera} und blendet mit dem
 * hinterlegten Profil ({@code #1728}). Der Automat bleibt unverändert: Es genügt ein {@link Supplier}.
 * Ohne Bindung für einen Zustand bleibt die bisherige Kamera aktiv.
 */
public final class StateDrivenCamera {

    private record Binding(VirtualCamera camera, CameraBrain.BlendCurve curve, double seconds) {
    }

    private final Supplier<?> stateSource;
    private final Map<String, Binding> bindings = new HashMap<>();
    private Binding active;
    private VirtualCamera.State from;
    private VirtualCamera.State output;
    private double elapsed;

    /**
     * Koppelt an einen Zustandsautomaten.
     *
     * @param stateSource liefert den aktuellen Zustand (Enum oder String; verglichen wird {@code toString()})
     */
    public StateDrivenCamera(Supplier<?> stateSource) {
        this.stateSource = Objects.requireNonNull(stateSource, "stateSource");
    }

    /**
     * Hinterlegt Kamera und Blend-Profil für einen Zustand.
     *
     * @param state Zustandsname, z. B. {@code Aiming}
     * @param camera Kamera
     * @param curve Blendkurve
     * @param seconds Blenddauer
     * @return diese Instanz
     */
    public StateDrivenCamera bind(String state, VirtualCamera camera, CameraBrain.BlendCurve curve,
                                  double seconds) {
        if (!(seconds >= 0)) {
            throw new IllegalArgumentException("seconds must be >= 0");
        }
        bindings.put(Objects.requireNonNull(state), new Binding(Objects.requireNonNull(camera), curve, seconds));
        return this;
    }

    /**
     * Liest den Zustand und führt die Blende weiter.
     *
     * @param dt Zeitschritt in Sekunden
     * @return aktueller Kamerazustand, {@code null} solange kein gebundener Zustand erreicht wurde
     */
    public VirtualCamera.State update(double dt) {
        Binding next = bindings.get(String.valueOf(stateSource.get()));
        if (next != null && next != active) {
            from = output;
            elapsed = 0.0;
            active = next;
        }
        if (active == null) {
            return null;
        }
        elapsed += dt;
        double t = active.seconds == 0 ? 1.0 : Math.min(1.0, elapsed / active.seconds);
        VirtualCamera.State target = active.camera.state();
        output = from == null || t >= 1.0 || active.curve == CameraBrain.BlendCurve.CUT
                ? target : from.blend(target, active.curve.apply(t));
        return output;
    }

    /** {@return aktive Kamera oder {@code null}} */
    public VirtualCamera activeCamera() {
        return active == null ? null : active.camera;
    }
}
