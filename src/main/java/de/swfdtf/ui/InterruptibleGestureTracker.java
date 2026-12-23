package de.swfdtf.ui;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Wisch- und Schubladengeste entlang einer Achse ({@code #1869}). Beim Ziehen folgt der Wert dem Zeiger 1:1 mit dem
 * Greifversatz (außerhalb der Haltepunkte mit Gummiband-Widerstand). Beim Loslassen wird die gemessene
 * Endgeschwindigkeit an eine Feder der {@link SpringTransitionEngine} übergeben; das Ziel ist der Haltepunkt nahe
 * der Schwungprojektion. Ein erneuter Griff übernimmt den angezeigten Wert ohne Sprung.
 */
public final class InterruptibleGestureTracker {

    private static final double DECELERATION = 0.998;
    private static final double VELOCITY_WINDOW_SECONDS = 0.1;
    private static final double RUBBER = 0.55;

    private record Sample(double time, double value) {
    }

    private final double[] snaps;
    private final double extent;
    private final UiMotion.Value spring;
    private final Deque<Sample> samples = new ArrayDeque<>();
    private double value;
    private double grabOffset;
    private boolean dragging;
    private boolean reduceMotion;

    /**
     * Erzeugt den Tracker.
     *
     * @param extent  Länge der Schublade (Maß für den Randwiderstand)
     * @param initial Startwert
     * @param snaps   Haltepunkte, z. B. {@code 0} (offen) und {@code extent} (geschlossen)
     */
    public InterruptibleGestureTracker(double extent, double initial, double... snaps) {
        if (snaps.length == 0 || !(extent > 0.0)) {
            throw new IllegalArgumentException("Haltepunkte und positive Länge erforderlich");
        }
        this.snaps = snaps.clone();
        Arrays.sort(this.snaps);
        this.extent = extent;
        this.value = initial;
        this.spring = new UiMotion.Value(initial, 0.8, 0.3);
    }

    /**
     * Schaltet „Bewegung reduzieren“: Loslassen springt direkt zum Ziel.
     *
     * @param reduce {@code true} für keine Bewegung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Greift die Schublade, auch mitten in einer Animation.
     *
     * @param pointer Zeigerposition auf der Achse
     * @param time    Zeitstempel in Sekunden
     */
    public void press(double pointer, double time) {
        dragging = true;
        grabOffset = pointer - unband(value);
        samples.clear();
        samples.add(new Sample(time, value));
    }

    /**
     * Zeigerbewegung während des Griffs.
     *
     * @param pointer Zeigerposition
     * @param time    Zeitstempel in Sekunden
     */
    public void drag(double pointer, double time) {
        if (!dragging) {
            return;
        }
        value = band(pointer - grabOffset);
        samples.add(new Sample(time, value));
        while (samples.size() > 2 && time - samples.peekFirst().time() > VELOCITY_WINDOW_SECONDS) {
            samples.removeFirst();
        }
    }

    /**
     * Lässt los und übergibt die Geschwindigkeit an die Feder.
     *
     * @param time Zeitstempel in Sekunden
     * @return gewählter Haltepunkt
     */
    public double release(double time) {
        dragging = false;
        double velocity = 0.0;
        Sample first = samples.peekFirst();
        Sample last = samples.peekLast();
        if (first != null && last.time() > first.time() && time - last.time() <= VELOCITY_WINDOW_SECONDS) {
            velocity = (last.value() - first.value()) / (last.time() - first.time());
        }
        double projected = value + velocity / 1000.0 * DECELERATION / (1.0 - DECELERATION);
        double target = snaps[0];
        for (double snap : snaps) {
            if (Math.abs(snap - projected) < Math.abs(target - projected)) {
                target = snap;
            }
        }
        animate(target, velocity);
        return target;
    }

    /**
     * Fährt programmatisch (z. B. Schließen-Knopf) zu einem Haltepunkt, vom angezeigten Wert aus.
     *
     * @param target Zielwert
     */
    public void animateTo(double target) {
        animate(target, spring.velocity());
    }

    private void animate(double target, double velocity) {
        spring.target(target);
        if (reduceMotion) {
            spring.snap(target);
            value = target;
        } else {
            spring.reset(value, velocity);
        }
    }

    /**
     * Schreibt die Feder fort.
     *
     * @param dt Sekunden
     */
    public void update(double dt) {
        if (!dragging) {
            if (spring.target() != value || spring.velocity() != 0.0) {
                spring.advance(dt);
                value = spring.get();
                if (spring.settled(0.05)) {
                    spring.snap(spring.target());
                    value = spring.target();
                }
            }
        }
    }

    /**
     * Angezeigter Wert.
     *
     * @return Position auf der Achse
     */
    public double value() {
        return value;
    }

    /**
     * Aktuelle Federgeschwindigkeit.
     *
     * @return Einheiten je Sekunde
     */
    public double velocity() {
        return dragging ? 0.0 : spring.velocity();
    }

    /**
     * Wird gerade gezogen?
     *
     * @return {@code true} zwischen Griff und Loslassen
     */
    public boolean isDragging() {
        return dragging;
    }

    private double band(double raw) {
        double min = snaps[0];
        double max = snaps[snaps.length - 1];
        if (raw < min) {
            return min - rubber(min - raw);
        }
        return raw > max ? max + rubber(raw - max) : raw;
    }

    private double rubber(double overshoot) {
        return extent * (1.0 - 1.0 / (overshoot * RUBBER / extent + 1.0));
    }

    private double unband(double shown) {
        double min = snaps[0];
        double max = snaps[snaps.length - 1];
        double over = shown < min ? min - shown : shown - max;
        if (over <= 0.0) {
            return shown;
        }
        double raw = extent / RUBBER * (1.0 / (1.0 - Math.min(over / extent, 0.99)) - 1.0);
        return shown < min ? min - raw : max + raw;
    }
}
