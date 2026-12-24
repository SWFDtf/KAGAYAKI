package de.swfdtf.ui;

/** Paketinterne Federhilfe: Dämpfungsmaß und Reaktionszeit nach der Apple-Stil-Leitlinie. */
final class UiMotion {

    private UiMotion() {
    }

    /**
     * Federwert mit fester Teilschrittweite.
     */
    static final class Value {
        private final SpringTransitionEngine.Spring spring;
        private double rest;

        Value(double start, double dampingRatio, double responseSeconds) {
            double omega = 2.0 * Math.PI / responseSeconds;
            this.spring = new SpringTransitionEngine.Spring(
                    new SpringTransitionEngine.SpringParams(omega * omega, 2.0 * dampingRatio * omega, 1.0), start);
        }

        void target(double target) {
            spring.setTarget(target);
        }

        double target() {
            return spring.target();
        }

        double get() {
            return spring.value();
        }

        double velocity() {
            return spring.velocity();
        }

        /** Setzt Position und Geschwindigkeit; das Ziel bleibt. */
        void reset(double position, double velocity) {
            spring.reset(position, velocity);
            rest = 0.0;
        }

        /** Springt ohne Bewegung auf den Wert. */
        void snap(double value) {
            spring.setTarget(value);
            reset(value, 0.0);
        }

        boolean settled(double tolerance) {
            return Math.abs(spring.value() - spring.target()) <= tolerance
                    && Math.abs(spring.velocity()) <= tolerance * 20.0;
        }

        void advance(double dt) {
            rest += Math.max(0.0, dt);
            while (rest >= SpringTransitionEngine.SUBSTEP_SECONDS) {
                spring.step(SpringTransitionEngine.SUBSTEP_SECONDS);
                rest -= SpringTransitionEngine.SUBSTEP_SECONDS;
            }
            spring.preview(rest);
        }
    }
}
