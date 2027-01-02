package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Schwung-Scrollen für Listen und Galerien mit exponentieller Reibung und elastischem Ende ({@code #2497}).
 * Nicht thread-sicher.
 */
public final class InertialScroller {

    private static final int SAMPLES = 5;
    private static final double FRICTION = 4.0;
    private static final double SPRING = 180.0;
    private static final double DAMPING = 27.0;
    private static final double OVERDRAG = 0.5;
    private static final double REST_SPEED = 5.0;
    private static final double STEP = 1.0 / 240.0;
    private static final double HOLD_STILL_SECONDS = 0.1;

    private record Sample(double pointer, double timeSeconds) {
    }

    private final Deque<Sample> samples = new ArrayDeque<>();
    private double scrollMax;
    private double offset;
    private double velocity;
    private boolean dragging;

    /**
     * Erstellt den Scroller.
     *
     * @param scrollMax größter Versatz ({@code >= 0})
     */
    public InertialScroller(double scrollMax) {
        setScrollMax(scrollMax);
    }

    /**
     * Setzt das Listenende.
     *
     * @param max größter Versatz, negative Werte zählen als 0
     */
    public void setScrollMax(double max) {
        this.scrollMax = Math.max(0.0, max);
    }

    /**
     * Beginnt eine Berührung und hält die laufende Bewegung an.
     *
     * @param pointer     Zeigerposition auf der Scrollachse
     * @param timeSeconds monotone Zeit
     */
    public void press(double pointer, double timeSeconds) {
        samples.clear();
        samples.add(new Sample(pointer, timeSeconds));
        velocity = 0.0;
        dragging = true;
    }

    /**
     * Zieht die Liste mit; außerhalb der Grenzen nur mit halber Wirkung.
     *
     * @param pointer     Zeigerposition
     * @param timeSeconds monotone Zeit
     */
    public void drag(double pointer, double timeSeconds) {
        if (!dragging) {
            return;
        }
        double delta = samples.getLast().pointer() - pointer;
        offset += offset < 0.0 || offset > scrollMax ? delta * OVERDRAG : delta;
        samples.add(new Sample(pointer, timeSeconds));
        if (samples.size() > SAMPLES) {
            samples.removeFirst();
        }
    }

    /**
     * Lässt los; die Geschwindigkeit folgt aus den letzten fünf Messpunkten. Wer vor dem Loslassen stillhält,
     * löst keinen Schwung aus.
     *
     * @param timeSeconds Zeitpunkt des Loslassens
     */
    public void release(double timeSeconds) {
        if (!dragging) {
            return;
        }
        dragging = false;
        Sample first = samples.getFirst();
        Sample last = samples.getLast();
        double span = last.timeSeconds() - first.timeSeconds();
        velocity = span > 0.0 && timeSeconds - last.timeSeconds() <= HOLD_STILL_SECONDS
                ? (first.pointer() - last.pointer()) / span : 0.0;
    }

    /**
     * Lässt die Bewegung ausklingen.
     *
     * @param dtSeconds vergangene Zeit
     */
    public void update(double dtSeconds) {
        if (dragging) {
            return;
        }
        for (double left = Math.min(dtSeconds, 1.0); left > 0.0; left -= STEP) {
            double dt = Math.min(STEP, left);
            double bound = Math.clamp(offset, 0.0, scrollMax);
            if (offset != bound) {
                velocity += ((bound - offset) * SPRING - velocity * DAMPING) * dt;
                double next = offset + velocity * dt;
                if ((next - bound) * (offset - bound) <= 0.0) {
                    offset = bound;
                    velocity = 0.0;
                } else {
                    offset = next;
                }
            } else {
                velocity *= Math.exp(-FRICTION * dt);
                offset += velocity * dt;
            }
            if (Math.abs(velocity) < REST_SPEED && Math.abs(offset - Math.clamp(offset, 0.0, scrollMax)) < 0.5) {
                velocity = 0.0;
                offset = Math.clamp(offset, 0.0, scrollMax);
            }
        }
    }

    /**
     * Liefert den Versatz.
     *
     * @return Versatz, während einer Überdehnung außerhalb {@code [0, scrollMax]}
     */
    public double offset() {
        return offset;
    }

    /**
     * Liefert die Geschwindigkeit.
     *
     * @return Einheiten je Sekunde
     */
    public double velocity() {
        return velocity;
    }
}
