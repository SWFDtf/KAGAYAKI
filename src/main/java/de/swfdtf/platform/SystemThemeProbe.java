package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Liest den Hell-/Dunkelmodus des Betriebssystems und merkt sich Wechsel ({@code #5506}).
 *
 * <p>Gelesen wird über die Bordwerkzeuge ({@code defaults}, {@code reg}, {@code gsettings}). {@link #start(long)}
 * fragt in einem Daemon-Thread ab; der Verbraucher holt Wechsel per {@link #pollChange()} auf seinem eigenen
 * Thread ab. Der erste gelesene Wert ist der Ausgangsstand und zählt nicht als Wechsel.</p>
 */
public final class SystemThemeProbe implements AutoCloseable {

    /** Erscheinungsbild des Betriebssystems. */
    public enum Appearance {
        /** Hell. */
        LIGHT,
        /** Dunkel. */
        DARK
    }

    private final Supplier<Optional<Appearance>> reader;
    private final AtomicReference<Appearance> pending = new AtomicReference<>();
    private Appearance last;
    private ScheduledExecutorService scheduler;

    /**
     * Erzeugt eine Probe über einen Leser.
     *
     * @param reader liefert das aktuelle Erscheinungsbild oder leer, wenn unbekannt
     */
    public SystemThemeProbe(Supplier<Optional<Appearance>> reader) {
        this.reader = reader;
    }

    /**
     * Probe für das laufende Betriebssystem.
     *
     * @return Probe
     */
    public static SystemThemeProbe system() {
        HostOs os = HostOs.current();
        return new SystemThemeProbe(() -> read(os));
    }

    /**
     * Liest das Erscheinungsbild einmal.
     *
     * @param os Betriebssystemfamilie
     * @return Erscheinungsbild oder leer, wenn es nicht ermittelbar ist
     */
    public static Optional<Appearance> read(HostOs os) {
        List<String> command = switch (os) {
            case MACOS -> List.of("/usr/bin/defaults", "read", "-g", "AppleInterfaceStyle");
            case WINDOWS -> List.of("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme");
            case LINUX -> List.of("gsettings", "get", "org.gnome.desktop.interface", "color-scheme");
            case OTHER -> List.of();
        };
        if (command.isEmpty()) {
            return Optional.empty();
        }
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return Optional.empty();
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return parse(os, process.exitValue(), output);
        } catch (IOException ex) {
            return Optional.empty();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    static Optional<Appearance> parse(HostOs os, int exitCode, String output) {
        String text = output.toLowerCase(Locale.ROOT);
        if (os == HostOs.MACOS) {
            if (exitCode == 0) {
                return Optional.of(text.contains("dark") ? Appearance.DARK : Appearance.LIGHT);
            }
            // Im Hellmodus fehlt der Schlüssel; andere Fehler sagen nichts aus.
            return text.contains("does not exist") ? Optional.of(Appearance.LIGHT) : Optional.empty();
        }
        if (exitCode != 0) {
            return Optional.empty();
        }
        if (os == HostOs.WINDOWS) {
            if (text.contains("0x0")) {
                return Optional.of(Appearance.DARK);
            }
            return text.contains("0x1") ? Optional.of(Appearance.LIGHT) : Optional.empty();
        }
        return Optional.of(text.contains("dark") ? Appearance.DARK : Appearance.LIGHT);
    }

    /**
     * Startet die wiederholte Abfrage.
     *
     * @param periodMillis Abstand zwischen zwei Abfragen
     */
    public synchronized void start(long periodMillis) {
        if (scheduler != null) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "kagayaki-theme-probe");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(this::refresh, 0L, periodMillis, TimeUnit.MILLISECONDS);
    }

    /** Liest einmal und merkt einen Wechsel vor. */
    public synchronized void refresh() {
        reader.get().ifPresent(now -> {
            if (last != null && now != last) {
                pending.set(now);
            }
            last = now;
        });
    }

    /**
     * Holt den jüngsten noch nicht abgeholten Wechsel.
     *
     * @return neues Erscheinungsbild oder leer
     */
    public Optional<Appearance> pollChange() {
        return Optional.ofNullable(pending.getAndSet(null));
    }

    @Override
    public synchronized void close() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }
}
