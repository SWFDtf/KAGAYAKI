package de.swfdtf.core;

import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Misst Joule pro Szene aus der Energieabrechnung des macOS-Kernels für den eigenen Prozess
 * ({@code proc_pid_rusage}, {@code ri_energy_nj}, nur Apple Silicon) ({@code #5612}, Prototyp).
 *
 * <p>Der Wert ist die vom Kernel modellierte CPU-Energie aller Threads des Prozesses. GPU, Display und Speicher
 * sind nicht enthalten; ein externes Messgerät ersetzt er nicht.</p>
 */
public final class SceneEnergyMeter {

    private static final int RUSAGE_INFO_V6 = 6;
    private static final int STRUCT_BYTES = 464;
    private static final int ENERGY_OFFSET = 336;

    /**
     * Messergebnis.
     *
     * @param joules Energie je Lauf
     */
    public record Report(List<Double> joules) {

        /** Kopiert die Werte. */
        public Report {
            joules = List.copyOf(joules);
        }

        /**
         * Mittelwert.
         *
         * @return Joule pro Szene
         */
        public double meanJoules() {
            return joules.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }

        /**
         * Relative Standardabweichung (Stichprobe).
         *
         * @return Streuung als Anteil des Mittelwerts
         */
        public double relativeStdDev() {
            double mean = meanJoules();
            double sum = joules.stream().mapToDouble(j -> (j - mean) * (j - mean)).sum();
            return Math.sqrt(sum / Math.max(1, joules.size() - 1)) / mean;
        }

        /**
         * Kurzbericht.
         *
         * @return Text
         */
        public String summary() {
            return String.format(Locale.ROOT, "%.4f J/Szene, Streuung %.2f %% (%d Läufe)",
                    meanJoules(), relativeStdDev() * 100, joules.size());
        }
    }

    private final MethodHandle rusage;

    /**
     * Bindet die Kernel-Schnittstelle.
     *
     * @throws IllegalStateException wenn {@link #isSupported()} falsch ist
     */
    public SceneEnergyMeter() {
        if (!isSupported()) {
            throw new IllegalStateException("Energiemessung nur auf macOS mit Apple Silicon");
        }
        this.rusage = ForeignAccess.function(null, "proc_pid_rusage", 'i', "iip");
    }

    /**
     * Gibt an, ob die Plattform Energiewerte liefert.
     *
     * @return {@code true} auf macOS arm64
     */
    public static boolean isSupported() {
        return System.getProperty("os.name", "").startsWith("Mac")
                && "aarch64".equals(System.getProperty("os.arch"));
    }

    /**
     * Bisher vom Prozess verbrauchte Energie.
     *
     * @return Nanojoule
     */
    public long processEnergyNanojoules() {
        Object arena = ForeignAccess.confinedArena();
        try (AutoCloseable scope = (AutoCloseable) arena) {
            Object segment = ForeignAccess.allocate(arena, STRUCT_BYTES, 8);
            ByteBuffer view = ForeignAccess.view(segment);
            int result = (int) ForeignAccess.call(rusage, Math.toIntExact(ProcessHandle.current().pid()),
                    RUSAGE_INFO_V6, segment);
            if (result != 0) {
                throw new IllegalStateException("proc_pid_rusage fehlgeschlagen: " + result);
            }
            return view.getLong(ENERGY_OFFSET);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Misst eine Szene mehrfach.
     *
     * @param scene  deterministische Szene
     * @param warmup Läufe ohne Messung (JIT)
     * @param runs   gemessene Läufe, mindestens 2
     * @return Ergebnis
     */
    public Report measure(Runnable scene, int warmup, int runs) {
        Objects.requireNonNull(scene, "scene");
        if (runs < 2) {
            throw new IllegalArgumentException("mindestens 2 Läufe");
        }
        for (int i = 0; i < warmup; i++) {
            scene.run();
        }
        List<Double> joules = new ArrayList<>(runs);
        for (int i = 0; i < runs; i++) {
            long before = processEnergyNanojoules();
            scene.run();
            joules.add((processEnergyNanojoules() - before) * 1e-9);
        }
        return new Report(joules);
    }
}
