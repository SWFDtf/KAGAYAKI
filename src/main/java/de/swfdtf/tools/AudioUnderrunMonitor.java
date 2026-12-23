package de.swfdtf.tools;

import de.swfdtf.audio.AudioChannel;
import de.swfdtf.audio.AudioOutputSink;
import de.swfdtf.core.EngineLogger;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Monitor für Stimmenpool, Puffer-Füllstände, DSP-Latenz und Underruns ({@code #1286}).
 *
 * <p>{@link #monitor} legt sich vor ein {@link AudioOutputSink}: Jeder Block verlängert die vorgepufferte
 * Spielzeit. Trifft der nächste Block erst nach deren Ende ein, ist das Gerät leergelaufen (Underrun).</p>
 */
public final class AudioUnderrunMonitor {

    /**
     * Momentaufnahme eines überwachten Kanals.
     *
     * @param underruns       Anzahl Underruns
     * @param bufferedNanos   aktuell vorgepufferte Spielzeit (Ringpuffer-Füllstand)
     * @param maxWriteNanos   längste Dauer einer Blockübergabe
     */
    public record ChannelStats(long underruns, long bufferedNanos, long maxWriteNanos) {
    }

    private static final class State {
        private long playableUntil;
        private long underruns;
        private long maxWriteNanos;
        private boolean started;
    }

    private final Map<String, State> channels = new ConcurrentHashMap<>();
    private final EngineLogger logger;
    private final LongSupplier clock;
    private volatile int activeSources;

    /**
     * Erzeugt den Monitor mit {@link System#nanoTime()}.
     *
     * @param logger Protokollziel
     */
    public AudioUnderrunMonitor(EngineLogger logger) {
        this(logger, System::nanoTime);
    }

    /**
     * Erzeugt den Monitor mit eigener Uhr.
     *
     * @param logger Protokollziel
     * @param clock  Nanosekunden-Uhr
     */
    public AudioUnderrunMonitor(EngineLogger logger, LongSupplier clock) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Umhüllt ein Ausgabeziel.
     *
     * @param channel    Kanalname
     * @param delegate   eigentliches Ziel
     * @param sampleRate Abtastrate in Hz
     * @return überwachtes Ziel
     */
    public AudioOutputSink monitor(String channel, AudioOutputSink delegate, int sampleRate) {
        Objects.requireNonNull(delegate, "delegate");
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        State state = channels.computeIfAbsent(channel, k -> new State());
        return (block, frames) -> {
            long now = clock.getAsLong();
            long underrun = 0;
            long count = 0;
            synchronized (state) {
                if (state.started && now - state.playableUntil > 0) {
                    underrun = now - state.playableUntil;
                    count = ++state.underruns;
                }
                long base = state.started && state.playableUntil - now > 0 ? state.playableUntil : now;
                state.playableUntil = base + frames * 1_000_000_000L / sampleRate;
                state.started = true;
            }
            if (underrun > 0) {
                logger.warn("Audio", String.format(Locale.ROOT, "Underrun #%d auf Kanal '%s' (Lücke %.1f ms)",
                        count, channel, underrun / 1e6));
            }
            delegate.write(block, frames);
            synchronized (state) {
                state.maxWriteNanos = Math.max(state.maxWriteNanos, clock.getAsLong() - now);
            }
        };
    }

    /**
     * Zählt die aktiven Quellen des Stimmenpools.
     *
     * @param pool Kanäle, z. B. aus {@code AudioEngine.getChannels()}
     * @return Anzahl spielender Kanäle
     */
    public int sampleSources(Map<String, AudioChannel> pool) {
        activeSources = (int) pool.values().stream().filter(AudioChannel::isPlaying).count();
        return activeSources;
    }

    /**
     * Stand aller Kanäle.
     *
     * @return Statistik je Kanalname
     */
    public Map<String, ChannelStats> stats() {
        long now = clock.getAsLong();
        Map<String, ChannelStats> out = new LinkedHashMap<>();
        channels.keySet().stream().sorted().forEach(name -> {
            State s = channels.get(name);
            synchronized (s) {
                out.put(name, new ChannelStats(s.underruns, s.started ? Math.max(0, s.playableUntil - now) : 0,
                        s.maxWriteNanos));
            }
        });
        return out;
    }

    /**
     * Sichtbare Anzeige des Monitors.
     *
     * @return Textzeilen mit Quellenzahl, Underrun-Zählern, Füllständen und Latenzen
     */
    public String render() {
        StringBuilder out = new StringBuilder("Aktive Quellen: " + activeSources + "\n");
        stats().forEach((name, s) -> out.append(String.format(Locale.ROOT,
                "%s | Underruns: %d | Puffer: %.1f ms | max. Latenz: %.1f ms%n",
                name, s.underruns(), s.bufferedNanos() / 1e6, s.maxWriteNanos() / 1e6)));
        return out.toString();
    }
}
