package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Räumliche 6D-Kameraerschütterungen ({@code #1662}): {@link Source} beschreibt einen abklingenden Positions- und
 * Rotationsimpuls mit Richtung und Reichweite, {@link Listener} sammelt Impulse und lenkt eine Kamera aus.
 */
public final class CameraImpulse {

    private CameraImpulse() {
    }

    /**
     * Impulsquelle.
     *
     * @param position            Weltposition
     * @param direction           Richtung mal Positionsamplitude
     * @param rotation            Rotationsamplitude als Drehvektor (Radiant)
     * @param duration            Abklingdauer in Sekunden
     * @param frequency           Schwingfrequenz in Hertz
     * @param dissipationDistance Reichweite; ab hier wirkt nichts mehr
     */
    public record Source(Vec3 position, Vec3 direction, Vec3 rotation, double duration, double frequency,
                         double dissipationDistance) {

        /**
         * Validiert die Quelle.
         *
         * @param position            Position
         * @param direction           Richtung
         * @param rotation            Drehvektor
         * @param duration            Dauer
         * @param frequency           Frequenz
         * @param dissipationDistance Reichweite
         */
        public Source {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(direction, "direction");
            Objects.requireNonNull(rotation, "rotation");
            if (!(duration > 0.0) || !(frequency > 0.0) || !(dissipationDistance > 0.0)) {
                throw new IllegalArgumentException("Dauer, Frequenz und Reichweite müssen positiv sein");
            }
        }
    }

    /**
     * Auslenkung einer Kamera.
     *
     * @param position Positionsversatz
     * @param rotation Drehvektor (Radiant)
     */
    public record Offset(Vec3 position, Vec3 rotation) {
    }

    /** Empfänger, der aktive Impulse hält. */
    public static final class Listener {

        private static final class Active {
            private final Source source;
            private double age;

            private Active(Source source) {
                this.source = source;
            }
        }

        private final List<Active> active = new ArrayList<>();

        /**
         * Erzeugt einen Empfänger ohne Impulse.
         */
        public Listener() {
        }

        /**
         * Nimmt einen Impuls an.
         *
         * @param source Quelle
         */
        public void emit(Source source) {
            active.add(new Active(Objects.requireNonNull(source, "source")));
        }

        /**
         * Schreitet in der Zeit fort und entfernt abgeklungene Impulse.
         *
         * @param dt Zeitschritt in Sekunden
         */
        public void advance(double dt) {
            active.removeIf(a -> {
                a.age += dt;
                return a.age >= a.source.duration();
            });
        }

        /**
         * Summiert die Auslenkung an einem Ort.
         *
         * @param listenerPosition Kameraposition
         * @return Auslenkung; exakt {@code 0.0} außerhalb aller Reichweiten
         */
        public Offset offset(Vec3 listenerPosition) {
            Vec3 position = Vec3.ZERO;
            Vec3 rotation = Vec3.ZERO;
            for (Active a : active) {
                Source s = a.source;
                double distance = listenerPosition.sub(s.position()).length();
                if (distance >= s.dissipationDistance()) {
                    continue;
                }
                double attenuation = 1.0 - distance / s.dissipationDistance();
                double decay = 1.0 - a.age / s.duration();
                double wave = attenuation * decay * decay * Math.cos(2.0 * Math.PI * s.frequency() * a.age);
                position = position.addScaled(s.direction(), wave);
                rotation = rotation.addScaled(s.rotation(), wave);
            }
            return new Offset(position, rotation);
        }

        /**
         * Wendet die Auslenkung auf einen Kamerazustand an.
         *
         * @param state Zustand
         * @return ausgelenkter Zustand
         */
        public VirtualCamera.State apply(VirtualCamera.State state) {
            Offset o = offset(state.position());
            if (o.position().lengthSquared() == 0.0 && o.rotation().lengthSquared() == 0.0) {
                return state;
            }
            Quat rotation = state.rotation().mul(Quat.exp(o.rotation())).normalize();
            return new VirtualCamera.State(state.position().add(o.position()), rotation, state.fovDegrees(),
                    state.focusDistance(), state.aperture());
        }
    }
}
