package de.swfdtf.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Warteschlange für Live-Region-Ansagen ({@code #1904}). {@code assertive} unterbricht eine laufende
 * {@code polite}-Ansage; {@code polite} wartet immer. Das Ende einer Ansage meldet {@link #speechFinished()},
 * ersatzweise schätzt {@link #update(double)} die Sprechdauer.
 */
public final class AriaLiveRegionManager {

    private static final double SECONDS_PER_CHAR = 1.0 / 14.0;
    private static final double PAUSE_SECONDS = 0.4;

    private record Message(String text, PlatformAccessibilityBridge.Politeness politeness) {
    }

    private final BiConsumer<String, PlatformAccessibilityBridge.Politeness> sink;
    private final Deque<Message> assertive = new ArrayDeque<>();
    private final Deque<Message> polite = new ArrayDeque<>();
    private Message current;
    private double remaining;

    /**
     * Erzeugt die Warteschlange.
     *
     * @param sink Sprachausgabe, z. B. {@code bridge::announce}
     */
    public AriaLiveRegionManager(BiConsumer<String, PlatformAccessibilityBridge.Politeness> sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Reiht eine Ansage ein.
     *
     * @param text       Text
     * @param politeness Dringlichkeit
     */
    public void announce(String text, PlatformAccessibilityBridge.Politeness politeness) {
        Message m = new Message(Objects.requireNonNull(text, "text"),
                Objects.requireNonNull(politeness, "politeness"));
        boolean urgent = politeness == PlatformAccessibilityBridge.Politeness.ASSERTIVE;
        if (current == null) {
            speak(m);
        } else if (urgent && current.politeness() == PlatformAccessibilityBridge.Politeness.POLITE) {
            polite.addFirst(current);
            speak(m);
        } else {
            (urgent ? assertive : polite).addLast(m);
        }
    }

    /** Die laufende Ansage ist zu Ende; die nächste beginnt. */
    public void speechFinished() {
        current = null;
        Message next = assertive.isEmpty() ? polite.pollFirst() : assertive.pollFirst();
        if (next != null) {
            speak(next);
        }
    }

    /**
     * Schreitet die geschätzte Sprechdauer fort.
     *
     * @param dt Sekunden
     */
    public void update(double dt) {
        if (current != null) {
            remaining -= dt;
            if (remaining <= 0.0) {
                speechFinished();
            }
        }
    }

    /**
     * Laufende Ansage.
     *
     * @return Text oder leer
     */
    public String speaking() {
        return current == null ? "" : current.text();
    }

    private void speak(Message m) {
        current = m;
        remaining = PAUSE_SECONDS + m.text().length() * SECONDS_PER_CHAR;
        sink.accept(m.text(), m.politeness());
    }
}
