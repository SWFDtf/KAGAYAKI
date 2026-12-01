package de.swfdtf.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Energiezustandsmodell ({@code #5445}).
 *
 * <p>Wertet einen {@link Snapshot} (Netz-/Akkubetrieb, Energiesparmodus, Ladestand) aus und stellt Frame-Limit und
 * Effektqualität ein:</p>
 * <ul>
 *   <li>Netzbetrieb ohne Energiesparmodus → Monitorrate, {@link EffectQuality#HIGH}</li>
 *   <li>Netzbetrieb mit Energiesparmodus → {@code min(Monitorrate, 60)}, {@link EffectQuality#MEDIUM}</li>
 *   <li>Akkubetrieb → {@value #BATTERY_FRAME_LIMIT} FPS, {@link EffectQuality#MEDIUM}</li>
 *   <li>Akkubetrieb mit Energiesparmodus oder Ladestand ≤ {@value #LOW_CHARGE_PERCENT} % →
 *       {@value #BATTERY_FRAME_LIMIT} FPS, {@link EffectQuality#LOW}</li>
 * </ul>
 * <p>Änderungen werden an die Senken gemeldet, z. B. {@code FramePacer::setTargetFps}. Echte Erkennung liefert
 * {@link #systemProbe()} (macOS {@code pmset -g batt}/{@code pmset -g}, Linux {@code /sys/class/power_supply});
 * Tests speisen simulierte Zustände direkt über {@link #update(Snapshot)} ein.</p>
 */
public final class PowerState {

    /** Frame-Limit im Akkubetrieb. */
    public static final int BATTERY_FRAME_LIMIT = 30;

    /** Ladestand, ab dem im Akkubetrieb die Effektqualität auf {@link EffectQuality#LOW} fällt. */
    public static final int LOW_CHARGE_PERCENT = 20;

    private static final Pattern PERCENT = Pattern.compile("(\\d{1,3})%");

    /** Energiequelle. */
    public enum PowerSource {
        /** Netzteil. */
        AC,
        /** Akku. */
        BATTERY,
        /** Unbekannt (wird wie Netzbetrieb behandelt). */
        UNKNOWN
    }

    /** Effektqualitätsstufe. */
    public enum EffectQuality {
        /** Volle Qualität. */
        HIGH,
        /** Reduzierte Partikel/Post-Effekte. */
        MEDIUM,
        /** Minimal. */
        LOW
    }

    /**
     * Gemessener Energiezustand.
     *
     * @param source        Energiequelle
     * @param powerSaving   ob der Energiesparmodus aktiv ist
     * @param chargePercent Ladestand in Prozent ({@code -1} = unbekannt)
     * @param charging      ob der Akku gerade lädt
     */
    public record Snapshot(PowerSource source, boolean powerSaving, int chargePercent, boolean charging) {

        /** Validiert die Quelle. */
        public Snapshot {
            Objects.requireNonNull(source, "source");
        }

        /**
         * Netzbetrieb ohne Energiesparmodus.
         *
         * @return Zustand
         */
        public static Snapshot mains() {
            return new Snapshot(PowerSource.AC, false, 100, false);
        }

        /**
         * Akkubetrieb.
         *
         * @param chargePercent Ladestand
         * @return Zustand
         */
        public static Snapshot battery(int chargePercent) {
            return new Snapshot(PowerSource.BATTERY, false, chargePercent, false);
        }
    }

    /** Quelle für Energiezustände. */
    @FunctionalInterface
    public interface Probe {

        /**
         * Liest den aktuellen Zustand.
         *
         * @return Zustand
         */
        Snapshot sample();
    }

    private final int monitorRefreshHz;
    private final IntConsumer frameLimitSink;
    private final Consumer<EffectQuality> qualitySink;
    private Snapshot snapshot;
    private int frameLimit;
    private EffectQuality effectQuality;

    /**
     * Erzeugt das Modell im Netzbetrieb und meldet den Startzustand sofort an die Senken.
     *
     * @param monitorRefreshHz Monitorrate (&gt; 0)
     * @param frameLimitSink   Senke für das Frame-Limit (z. B. {@code FramePacer::setTargetFps})
     * @param qualitySink      Senke für die Effektqualität
     */
    public PowerState(int monitorRefreshHz, IntConsumer frameLimitSink, Consumer<EffectQuality> qualitySink) {
        if (monitorRefreshHz <= 0) {
            throw new IllegalArgumentException("monitorRefreshHz muss positiv sein");
        }
        this.monitorRefreshHz = monitorRefreshHz;
        this.frameLimitSink = frameLimitSink != null ? frameLimitSink : fps -> { };
        this.qualitySink = qualitySink != null ? qualitySink : q -> { };
        apply(Snapshot.mains(), true);
    }

    /**
     * Übernimmt einen neuen Zustand und meldet geänderte Werte an die Senken.
     *
     * @param next neuer Zustand
     */
    public void update(Snapshot next) {
        apply(Objects.requireNonNull(next, "next"), false);
    }

    /**
     * Liest den Zustand aus einer Probe und übernimmt ihn.
     *
     * @param probe Probe
     */
    public void poll(Probe probe) {
        update(probe.sample());
    }

    private void apply(Snapshot next, boolean force) {
        boolean battery = next.source() == PowerSource.BATTERY;
        boolean low = next.powerSaving() || (next.chargePercent() >= 0 && next.chargePercent() <= LOW_CHARGE_PERCENT);
        int limit;
        EffectQuality quality;
        if (battery) {
            limit = BATTERY_FRAME_LIMIT;
            quality = low ? EffectQuality.LOW : EffectQuality.MEDIUM;
        } else if (next.powerSaving()) {
            limit = Math.min(monitorRefreshHz, 60);
            quality = EffectQuality.MEDIUM;
        } else {
            limit = monitorRefreshHz;
            quality = EffectQuality.HIGH;
        }
        this.snapshot = next;
        if (force || limit != frameLimit) {
            frameLimit = limit;
            frameLimitSink.accept(limit);
        }
        if (force || quality != effectQuality) {
            effectQuality = quality;
            qualitySink.accept(quality);
        }
    }

    /**
     * Liefert das aktuelle Frame-Limit.
     *
     * @return FPS-Limit
     */
    public int frameLimit() {
        return frameLimit;
    }

    /**
     * Liefert die aktuelle Effektqualität.
     *
     * @return Qualität
     */
    public EffectQuality effectQuality() {
        return effectQuality;
    }

    /**
     * Liefert den zuletzt übernommenen Zustand.
     *
     * @return Zustand
     */
    public Snapshot snapshot() {
        return snapshot;
    }

    /**
     * Liefert die Monitorrate.
     *
     * @return Hz
     */
    public int monitorRefreshHz() {
        return monitorRefreshHz;
    }

    // ------------------------------------------------------------------ Systemerkennung

    /**
     * Wertet die Ausgaben von {@code pmset -g batt} und {@code pmset -g} (macOS) aus.
     *
     * @param batt     Ausgabe von {@code pmset -g batt}
     * @param settings Ausgabe von {@code pmset -g} ({@code lowpowermode 1} = Energiesparmodus), darf leer sein
     * @return Zustand
     */
    public static Snapshot parsePmset(String batt, String settings) {
        String b = batt != null ? batt : "";
        PowerSource source = b.contains("'Battery Power'") ? PowerSource.BATTERY
                : b.contains("'AC Power'") ? PowerSource.AC : PowerSource.UNKNOWN;
        Matcher m = PERCENT.matcher(b);
        int percent = m.find() ? Integer.parseInt(m.group(1)) : -1;
        String lower = b.toLowerCase(Locale.ROOT);
        boolean charging = lower.contains("; charging;") || lower.contains("; charged;");
        boolean lowPower = settings != null && settings.lines()
                .map(String::trim)
                .anyMatch(l -> l.matches("lowpowermode\\s+1"));
        return new Snapshot(source, lowPower, percent, charging);
    }

    /**
     * Wertet {@code /sys/class/power_supply} (Linux) aus: ein Netzteil mit {@code online=1} bedeutet Netzbetrieb,
     * sonst Akkubetrieb, sobald eine Batterie existiert.
     *
     * @param powerSupplyDir Verzeichnis {@code /sys/class/power_supply} (oder Testkopie)
     * @return Zustand
     * @throws IOException bei Lesefehlern
     */
    public static Snapshot parseLinuxSysfs(Path powerSupplyDir) throws IOException {
        if (!Files.isDirectory(powerSupplyDir)) {
            return new Snapshot(PowerSource.UNKNOWN, false, -1, false);
        }
        boolean acOnline = false;
        boolean hasBattery = false;
        int percent = -1;
        boolean charging = false;
        List<Path> supplies;
        try (Stream<Path> list = Files.list(powerSupplyDir)) {
            supplies = list.sorted().toList();
        }
        for (Path supply : supplies) {
            String type = read(supply.resolve("type"));
            if ("Mains".equalsIgnoreCase(type) && "1".equals(read(supply.resolve("online")))) {
                acOnline = true;
            } else if ("Battery".equalsIgnoreCase(type)) {
                hasBattery = true;
                String capacity = read(supply.resolve("capacity"));
                if (!capacity.isEmpty()) {
                    percent = Integer.parseInt(capacity);
                }
                charging |= "Charging".equalsIgnoreCase(read(supply.resolve("status")));
            }
        }
        PowerSource source = acOnline ? PowerSource.AC : hasBattery ? PowerSource.BATTERY : PowerSource.UNKNOWN;
        return new Snapshot(source, false, percent, charging);
    }

    private static String read(Path file) throws IOException {
        return Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8).trim() : "";
    }

    /**
     * Liefert eine Probe für das Host-System (macOS per {@code pmset}, Linux per sysfs, sonst {@code UNKNOWN}).
     * Fehler beim Abfragen ergeben {@link PowerSource#UNKNOWN} statt einer Ausnahme.
     *
     * @return Probe
     */
    public static Probe systemProbe() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        Snapshot unknown = new Snapshot(PowerSource.UNKNOWN, false, -1, false);
        if (os.contains("mac")) {
            return () -> {
                try {
                    return parsePmset(run("pmset", "-g", "batt"), run("pmset", "-g"));
                } catch (IOException ex) {
                    return unknown;
                }
            };
        }
        if (os.contains("linux")) {
            return () -> {
                try {
                    return parseLinuxSysfs(Path.of("/sys/class/power_supply"));
                } catch (IOException | RuntimeException ex) {
                    return unknown;
                }
            };
        }
        return () -> unknown;
    }

    private static String run(String... cmd) throws IOException {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        try {
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(2, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                throw new IOException("Zeitüberschreitung: " + String.join(" ", cmd));
            }
            return out;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("unterbrochen", ex);
        }
    }
}
