package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Korreliert Frame-Spikes mit Ereignissen auf gemeinsamer Mikrosekunden-Zeitachse ({@code #1348}). Ein Frame über
 * dem Schwellwert wird dem zeitlich nächsten Ereignis (Szenenwechsel, Asset-Upload, GC-Pause, Label-Wechsel) im
 * Toleranzfenster zugeordnet; ohne Treffer bleibt die Zuordnung leer.
 */
public final class TelemetryCorrelator {

    /**
     * Frame-Messung.
     *
     * @param timeMicros Zeitpunkt des Frame-Endes in Mikrosekunden
     * @param frameMillis Frame-Zeit in Millisekunden
     */
    public record FrameSample(long timeMicros, double frameMillis) {
    }

    /**
     * Ereignis auf der Zeitachse.
     *
     * @param timeMicros Zeitpunkt in Mikrosekunden
     * @param kind       Art, z. B. {@code scene}, {@code asset-upload}, {@code gc}, {@code label}
     * @param detail     Detail, z. B. Szenen- oder Assetname
     */
    public record Event(long timeMicros, String kind, String detail) {
        /** Prüft die Pflichtfelder. */
        public Event {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(detail, "detail");
        }
    }

    /**
     * Zuordnung eines Spikes.
     *
     * @param frame  der Spike-Frame
     * @param cause  nächstes Ereignis im Fenster, {@code null} wenn keines zugeordnet werden konnte
     */
    public record Correlation(FrameSample frame, Event cause) {
    }

    private TelemetryCorrelator() {
    }

    /**
     * Ordnet jeden Frame über dem Schwellwert dem nächsten Ereignis innerhalb des Fensters zu.
     *
     * @param frames          Frame-Messungen, aufsteigend nach Zeit
     * @param events          Ereignisse, beliebige Reihenfolge
     * @param spikeMillis     Schwellwert in Millisekunden
     * @param windowMicros    maximale Entfernung zwischen Frame und Ereignis in Mikrosekunden
     * @return Zuordnungen je Spike in Frame-Reihenfolge
     */
    public static List<Correlation> correlate(List<FrameSample> frames, List<Event> events, double spikeMillis,
            long windowMicros) {
        Objects.requireNonNull(frames, "frames");
        Objects.requireNonNull(events, "events");
        if (windowMicros < 0) {
            throw new IllegalArgumentException("windowMicros < 0");
        }
        List<Correlation> result = new ArrayList<>();
        for (FrameSample frame : frames) {
            if (frame.frameMillis() <= spikeMillis) {
                continue;
            }
            Event best = null;
            long bestDistance = Long.MAX_VALUE;
            for (Event event : events) {
                long distance = Math.abs(event.timeMicros() - frame.timeMicros());
                if (distance <= windowMicros && distance < bestDistance) {
                    best = event;
                    bestDistance = distance;
                }
            }
            result.add(new Correlation(frame, best));
        }
        return List.copyOf(result);
    }
}
