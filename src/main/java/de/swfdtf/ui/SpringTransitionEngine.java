package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Deklarative UI-State-Machine mit Federphysik-Transitions ({@code #1826}).
 *
 * <p>Jeder gebundene {@link UiNode} befindet sich in genau einem {@link VisualState} ({@code normal},
 * {@code hover}, {@code pressed}, {@code focused}, {@code disabled}), abgeleitet aus seinen Flags. Für jede
 * animierte Eigenschaft ({@code alpha}, {@code scale}, {@code offset_x}, {@code offset_y} oder frei benannt)
 * zieht eine gedämpfte harmonische Feder ({@code m·x'' = −k·(x − Ziel) − c·x'}) den Wert zum Zielwert des
 * aktuellen Zustands. {@code alpha} wird direkt auf {@link UiNode#setAlpha(float)} angewandt, alle anderen Werte
 * sind über {@link #value(UiNode, String)} für Renderer abrufbar.</p>
 *
 * <p>Bildratenunabhängigkeit: Die Integration erfolgt per klassischem Runge-Kutta 4. Ordnung in festen
 * Teilschritten von {@link #SUBSTEP_SECONDS} (1/720 s, gemeinsamer Teiler von 30, 60, 72, 90, 120, 144, 180,
 * 240 Hz). Der nicht durch Teilschritte gedeckte Rest eines Frames wird als unverbindlicher RK4-Teilschritt vom
 * letzten festen Zustand aus angezeigt, ohne den Zustand fortzuschreiben. Damit liegen alle Bildraten auf
 * derselben Zielkurve.</p>
 */
public final class SpringTransitionEngine {

    /** Fester Integrations-Teilschritt in Sekunden. */
    public static final double SUBSTEP_SECONDS = 1.0 / 720.0;

    /** Visueller Interaktionszustand. */
    public enum VisualState {
        /** Ruhezustand. */
        NORMAL,
        /** Maus über dem Element. */
        HOVER,
        /** Gedrückt. */
        PRESSED,
        /** Fokussiert (Tastatur/Gamepad). */
        FOCUSED,
        /** Deaktiviert. */
        DISABLED;

        /**
         * Leitet den Zustand aus den Flags eines Knotens ab (Priorität: disabled, pressed, hover, focused,
         * normal).
         *
         * @param node Knoten
         * @return Zustand
         */
        public static VisualState of(UiNode node) {
            if (!node.isEnabled()) {
                return DISABLED;
            }
            if (node.isPressed()) {
                return PRESSED;
            }
            if (node.isHovered()) {
                return HOVER;
            }
            if (node.isFocused()) {
                return FOCUSED;
            }
            return NORMAL;
        }

        /**
         * Parst einen {@code .vjava}-Zustandsnamen.
         *
         * @param name z. B. {@code "hover"}
         * @return Zustand
         * @throws IllegalArgumentException bei unbekanntem Namen
         */
        public static VisualState parse(String name) {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        }
    }

    /**
     * Federparameter.
     *
     * @param stiffness Federkonstante {@code k} (&gt; 0)
     * @param damping   Dämpfung {@code c} (≥ 0)
     * @param mass      Masse {@code m} (&gt; 0)
     */
    public record SpringParams(double stiffness, double damping, double mass) {
        /** Standard wie bei gängigen UI-Federn: {@code k = 170, c = 26, m = 1}. */
        public static final SpringParams DEFAULT = new SpringParams(170.0, 26.0, 1.0);

        /** Validiert die Parameter. */
        public SpringParams {
            if (!(stiffness > 0.0) || !(mass > 0.0) || !(damping >= 0.0)) {
                throw new IllegalArgumentException("Ungültige Federparameter: k=" + stiffness
                        + ", c=" + damping + ", m=" + mass);
            }
        }
    }

    /** Einzelne gedämpfte Feder mit RK4-Integration. */
    public static final class Spring {
        private final SpringParams params;
        private double position;
        private double velocity;
        private double target;
        private double displayPosition;
        private boolean overshootAllowed = true;

        /**
         * Erzeugt eine ruhende Feder.
         *
         * @param params Parameter
         * @param start  Startwert (= Ziel)
         */
        public Spring(SpringParams params, double start) {
            this.params = Objects.requireNonNull(params, "params");
            this.position = start;
            this.target = start;
            this.displayPosition = start;
        }

        /**
         * Erlaubt oder sperrt das Überschwingen ({@code #1911}); gesperrt gilt mindestens kritische Dämpfung.
         *
         * @param allowed {@code true} für die eigenen Parameter
         */
        public void setOvershootAllowed(boolean allowed) {
            this.overshootAllowed = allowed;
        }

        /**
         * Wirksamer Dämpfungsgrad {@code zeta}.
         *
         * @return {@code zeta}
         */
        public double dampingRatio() {
            return damping() / critical();
        }

        private double critical() {
            return 2.0 * Math.sqrt(params.stiffness() * params.mass());
        }

        private double damping() {
            return overshootAllowed ? params.damping() : Math.max(params.damping(), critical());
        }

        /**
         * Setzt den Zielwert.
         *
         * @param value Ziel
         */
        public void setTarget(double value) {
            this.target = value;
        }

        /**
         * Liefert den Zielwert.
         *
         * @return Ziel
         */
        public double target() {
            return target;
        }

        /**
         * Liefert die zuletzt angezeigte Position (inkl. Rest-Teilschritt).
         *
         * @return Position
         */
        public double value() {
            return displayPosition;
        }

        /**
         * Liefert die Geschwindigkeit des letzten festen Zustands.
         *
         * @return Geschwindigkeit
         */
        public double velocity() {
            return velocity;
        }

        /**
         * Übernimmt Position und Geschwindigkeit, z. B. nach einer Geste ({@code #1869}). Das Ziel bleibt.
         *
         * @param newPosition Position
         * @param newVelocity Geschwindigkeit in Einheiten je Sekunde
         */
        public void reset(double newPosition, double newVelocity) {
            this.position = newPosition;
            this.velocity = newVelocity;
            this.displayPosition = newPosition;
        }

        /**
         * Integriert einen festen RK4-Schritt und übernimmt den Zustand.
         *
         * @param h Schrittweite in Sekunden
         */
        public void step(double h) {
            double[] next = rk4(position, velocity, h);
            position = next[0];
            velocity = next[1];
            displayPosition = position;
        }

        /**
         * Berechnet den Anzeigewert {@code remainder} Sekunden nach dem letzten festen Zustand, ohne ihn zu
         * übernehmen.
         *
         * @param remainder Rest in Sekunden (≥ 0)
         */
        public void preview(double remainder) {
            displayPosition = remainder > 0.0 ? rk4(position, velocity, remainder)[0] : position;
        }

        /**
         * Liefert, ob die Feder (nahezu) ruht.
         *
         * @return {@code true}, wenn Abstand und Geschwindigkeit unter {@code 1e-6} liegen
         */
        public boolean isAtRest() {
            return Math.abs(position - target) < 1.0e-6 && Math.abs(velocity) < 1.0e-6;
        }

        private double acceleration(double x, double v) {
            return (-params.stiffness() * (x - target) - damping() * v) / params.mass();
        }

        private double[] rk4(double x, double v, double h) {
            double k1x = v;
            double k1v = acceleration(x, v);
            double k2x = v + 0.5 * h * k1v;
            double k2v = acceleration(x + 0.5 * h * k1x, v + 0.5 * h * k1v);
            double k3x = v + 0.5 * h * k2v;
            double k3v = acceleration(x + 0.5 * h * k2x, v + 0.5 * h * k2v);
            double k4x = v + h * k3v;
            double k4v = acceleration(x + h * k3x, v + h * k3v);
            return new double[] {
                x + h / 6.0 * (k1x + 2.0 * k2x + 2.0 * k3x + k4x),
                v + h / 6.0 * (k1v + 2.0 * k2v + 2.0 * k3v + k4v)
            };
        }
    }

    /** Deklarative Transition ({@code .vjava}-Block {@code transition:}). */
    public static final class TransitionSpec {
        private final SpringParams params;
        private final Map<VisualState, Map<String, Double>> values = new EnumMap<>(VisualState.class);

        /**
         * Erzeugt eine Transition.
         *
         * @param params Federparameter
         */
        public TransitionSpec(SpringParams params) {
            this.params = Objects.requireNonNull(params, "params");
        }

        /**
         * Setzt den Zielwert einer Eigenschaft in einem Zustand.
         *
         * @param state    Zustand
         * @param property Eigenschaft
         * @param value    Zielwert
         * @return diese Transition
         */
        public TransitionSpec set(VisualState state, String property, double value) {
            values.computeIfAbsent(state, ignored -> new LinkedHashMap<>())
                    .put(property.toLowerCase(Locale.ROOT), value);
            return this;
        }

        /**
         * Liefert die Federparameter.
         *
         * @return Parameter
         */
        public SpringParams params() {
            return params;
        }

        /**
         * Liefert alle animierten Eigenschaften.
         *
         * @return Eigenschaftsnamen
         */
        public List<String> properties() {
            List<String> out = new ArrayList<>();
            for (Map<String, Double> m : values.values()) {
                for (String p : m.keySet()) {
                    if (!out.contains(p)) {
                        out.add(p);
                    }
                }
            }
            return out;
        }

        /**
         * Liefert den Zielwert einer Eigenschaft im Zustand (Rückfall: {@code normal}, dann Eigenschafts-Default
         * {@code 1} für {@code alpha}/{@code scale}, sonst {@code 0}).
         *
         * @param state    Zustand
         * @param property Eigenschaft
         * @return Zielwert
         */
        public double targetFor(VisualState state, String property) {
            Map<String, Double> m = values.get(state);
            if (m != null && m.containsKey(property)) {
                return m.get(property);
            }
            Map<String, Double> normal = values.get(VisualState.NORMAL);
            if (normal != null && normal.containsKey(property)) {
                return normal.get(property);
            }
            return "alpha".equals(property) || "scale".equals(property) ? 1.0 : 0.0;
        }
    }

    private static final class Binding {
        private final UiNode node;
        private final TransitionSpec spec;
        private final String[] properties;
        private final Spring[] springs;
        private VisualState state;

        Binding(UiNode node, TransitionSpec spec) {
            this.node = node;
            this.spec = spec;
            List<String> props = spec.properties();
            this.properties = props.toArray(new String[0]);
            this.springs = new Spring[properties.length];
            this.state = VisualState.of(node);
            for (int i = 0; i < properties.length; i++) {
                springs[i] = new Spring(spec.params(), spec.targetFor(state, properties[i]));
            }
        }
    }

    private final Map<UiNode, Binding> bindings = new IdentityHashMap<>();
    private final List<Binding> order = new ArrayList<>();
    private double accumulator;
    private long substeps;
    private boolean overshootAllowed = true;

    /** Erzeugt eine leere Engine. */
    public SpringTransitionEngine() {
    }

    /**
     * Bindet eine Transition an einen Knoten (ersetzt eine bestehende Bindung).
     *
     * @param node Knoten
     * @param spec Transition
     */
    public void bind(UiNode node, TransitionSpec spec) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(spec, "spec");
        Binding b = new Binding(node, spec);
        Binding old = bindings.put(node, b);
        if (old != null) {
            order.remove(old);
        }
        order.add(b);
        for (Spring s : b.springs) {
            s.setOvershootAllowed(overshootAllowed);
        }
        apply(b);
    }

    /**
     * Erlaubt oder sperrt das Überschwingen aller laufenden und künftigen Federn ({@code #1911}).
     *
     * @param allowed {@code false} klemmt auf kritische Dämpfung
     */
    public void setOvershootAllowed(boolean allowed) {
        if (overshootAllowed != allowed) {
            overshootAllowed = allowed;
            for (Binding b : order) {
                for (Spring s : b.springs) {
                    s.setOvershootAllowed(allowed);
                }
            }
        }
    }

    /**
     * Liefert die Transition eines Knotens.
     *
     * @param node Knoten
     * @return Transition oder {@code null}
     */
    public TransitionSpec specOf(UiNode node) {
        Binding b = bindings.get(node);
        return b != null ? b.spec : null;
    }

    /**
     * Liefert den aktuellen visuellen Zustand eines gebundenen Knotens.
     *
     * @param node Knoten
     * @return Zustand oder {@code null}
     */
    public VisualState stateOf(UiNode node) {
        Binding b = bindings.get(node);
        return b != null ? b.state : null;
    }

    /**
     * Liefert den animierten Wert einer Eigenschaft.
     *
     * @param node     Knoten
     * @param property Eigenschaft
     * @return Wert oder {@code NaN}, falls nicht animiert
     */
    public double value(UiNode node, String property) {
        Binding b = bindings.get(node);
        if (b == null) {
            return Double.NaN;
        }
        String key = property.toLowerCase(Locale.ROOT);
        for (int i = 0; i < b.properties.length; i++) {
            if (b.properties[i].equals(key)) {
                return b.springs[i].value();
            }
        }
        return Double.NaN;
    }

    /**
     * Liefert die Anzahl ausgeführter fester Teilschritte.
     *
     * @return Teilschritte
     */
    public long substeps() {
        return substeps;
    }

    /**
     * Rückt alle Federn um {@code dt} Sekunden vor: Zustände auflösen, Ziele setzen, feste RK4-Teilschritte
     * integrieren und den Rest als Vorschau anzeigen.
     *
     * @param dt Framezeit in Sekunden
     */
    public void update(double dt) {
        if (!(dt > 0.0)) {
            return;
        }
        for (Binding b : order) {
            VisualState now = VisualState.of(b.node);
            if (now != b.state) {
                b.state = now;
                for (int i = 0; i < b.properties.length; i++) {
                    b.springs[i].setTarget(b.spec.targetFor(now, b.properties[i]));
                }
            }
        }
        accumulator += dt;
        long steps = (long) Math.floor(accumulator / SUBSTEP_SECONDS + 1.0e-6);
        accumulator = Math.max(0.0, accumulator - steps * SUBSTEP_SECONDS);
        substeps += steps;
        for (Binding b : order) {
            for (Spring s : b.springs) {
                for (long k = 0; k < steps; k++) {
                    s.step(SUBSTEP_SECONDS);
                }
                s.preview(accumulator);
            }
            apply(b);
        }
    }

    private static void apply(Binding b) {
        for (int i = 0; i < b.properties.length; i++) {
            if ("alpha".equals(b.properties[i])) {
                b.node.setAlpha((float) Math.max(0.0, Math.min(1.0, b.springs[i].value())));
            }
        }
    }
}
