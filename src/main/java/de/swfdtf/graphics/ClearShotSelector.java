package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.List;
import java.util.Objects;

/**
 * ClearShot ({@code #1661}): hält die Live-Kamera, solange sie freie Sicht auf das Ziel hat, und wechselt bei
 * Verdeckung spätestens nach {@code cooldown} auf die beste unverdeckte Kamera (höchste Priorität, dann nächste).
 */
public final class ClearShotSelector {

    /** Sichtlinienprüfung (z. B. Raycast gegen die Physikwelt). */
    @FunctionalInterface
    public interface Occlusion {

        /**
         * Prüft die Strecke.
         *
         * @param from Kameraposition
         * @param to   Zielpunkt
         * @return {@code true}, wenn ein Hindernis dazwischen liegt
         */
        boolean blocked(Vec3 from, Vec3 to);
    }

    private final List<VirtualCamera> cameras;
    private final Occlusion occlusion;
    private final double cooldown;
    private VirtualCamera live;
    private double sinceSwitch;

    /**
     * Erzeugt den Selector; die erste Kamera ist zunächst live.
     *
     * @param cameras   Kameras (mindestens eine)
     * @param occlusion Sichtlinienprüfung
     * @param cooldown  Mindestabstand zweier Wechsel in Sekunden
     */
    public ClearShotSelector(List<VirtualCamera> cameras, Occlusion occlusion, double cooldown) {
        this.cameras = List.copyOf(cameras);
        this.occlusion = Objects.requireNonNull(occlusion, "occlusion");
        if (this.cameras.isEmpty() || !(cooldown >= 0.0)) {
            throw new IllegalArgumentException("Mindestens eine Kamera und cooldown >= 0");
        }
        this.cooldown = cooldown;
        this.live = this.cameras.getFirst();
        this.sinceSwitch = cooldown;
    }

    /**
     * Aktualisiert die Auswahl.
     *
     * @param target Zielpunkt
     * @param dt     Zeitschritt in Sekunden
     * @return Live-Kamera
     */
    public VirtualCamera update(Vec3 target, double dt) {
        sinceSwitch += dt;
        if (sinceSwitch + 1e-9 < cooldown || !occlusion.blocked(live.state().position(), target)) {
            return live;
        }
        VirtualCamera best = null;
        double bestDistance = 0.0;
        for (VirtualCamera camera : cameras) {
            Vec3 position = camera.state().position();
            if (!camera.isEnabled() || occlusion.blocked(position, target)) {
                continue;
            }
            double distance = position.sub(target).lengthSquared();
            if (best == null || camera.priority() > best.priority()
                    || camera.priority() == best.priority() && distance < bestDistance) {
                best = camera;
                bestDistance = distance;
            }
        }
        if (best != null) {
            live = best;
            sinceSwitch = 0.0;
        }
        return live;
    }
}
