package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Plattformunabhängige Brücke zur Blickverfolgung ({@code #2439}): verwaltet {@link GazeProvider} (Tobii Stream
 * Engine, OpenXR {@code XR_EXT_eye_gaze_interaction}, Webcam), wählt den verfügbaren Provider mit der höchsten
 * Priorität (Reihenfolge von {@link GazeProvider.Kind}, bei Gleichstand die frühere Registrierung) und glättet
 * dessen Rohdaten über {@link GazeSmoother} (One-Euro-Filter mit Sakkadenerkennung). Fällt der aktive Provider
 * aus, wird beim nächsten {@link #update()} automatisch der nächstbeste gewählt und der Filter zurückgesetzt.
 * Nicht thread-sicher; gedacht für den Hauptschleifen-Thread.
 */
public final class GazeTrackingService implements AutoCloseable {

    private final GazeSmoother.Config config;
    private final List<GazeProvider> providers = new ArrayList<>();
    private GazeSmoother smoother;
    private GazeProvider active;
    private GazeSample latest;

    /** Erstellt einen Dienst mit {@link GazeSmoother.Config#DEFAULT}. */
    public GazeTrackingService() {
        this(GazeSmoother.Config.DEFAULT);
    }

    /**
     * Erstellt einen Dienst.
     *
     * @param config Glättungsparameter
     */
    public GazeTrackingService(GazeSmoother.Config config) {
        this.config = Objects.requireNonNull(config, "config");
        this.smoother = new GazeSmoother(config);
    }

    /**
     * Registriert einen Provider.
     *
     * @param provider Provider
     */
    public void register(GazeProvider provider) {
        providers.add(Objects.requireNonNull(provider, "provider"));
    }

    /**
     * Liefert den derzeit besten verfügbaren Provider.
     *
     * @return Provider oder leer, wenn keiner verfügbar ist
     */
    public Optional<GazeProvider> activeProvider() {
        return providers.stream().filter(GazeProvider::isAvailable)
                .min(Comparator.comparing(GazeProvider::kind));
    }

    /**
     * Holt alle wartenden Rohpunkte des aktiven Providers und gibt den zuletzt geglätteten Punkt zurück.
     *
     * @return geglätteter Punkt oder leer, wenn kein Provider verfügbar ist oder nichts Neues vorliegt
     */
    public Optional<GazeSample> update() {
        Optional<GazeProvider> best = activeProvider();
        if (best.isEmpty()) {
            active = null;
            return Optional.empty();
        }
        if (best.get() != active) {
            active = best.get();
            smoother = new GazeSmoother(config);
            latest = null;
        }
        GazeSample result = null;
        for (Optional<GazeSample> raw = active.poll(); raw.isPresent(); raw = active.poll()) {
            result = smoother.accept(raw.get());
        }
        if (result != null) {
            latest = result;
        }
        return Optional.ofNullable(result);
    }

    /**
     * Glättet einen einzelnen Rohpunkt, ohne einen Provider zu verwenden (Wiedergabe aufgezeichneter Daten).
     *
     * @param raw Rohpunkt
     * @return geglätteter Punkt
     */
    public GazeSample process(GazeSample raw) {
        latest = smoother.accept(raw);
        return latest;
    }

    /**
     * Liefert den zuletzt geglätteten Punkt.
     *
     * @return Punkt oder leer
     */
    public Optional<GazeSample> latest() {
        return Optional.ofNullable(latest);
    }

    /**
     * Liefert die Anzahl der seit dem letzten Providerwechsel erkannten Sakkaden.
     *
     * @return Anzahl
     */
    public long saccadeCount() {
        return smoother.saccadeCount();
    }

    @Override
    public void close() {
        providers.forEach(GazeProvider::close);
        providers.clear();
        active = null;
    }
}
