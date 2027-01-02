package de.swfdtf.core;

import org.lwjgl.system.APIUtil;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Thread-Affinität und Core-Pinning-Hints für Audio- und Render-Worker ({@code #3444}).
 *
 * <p>Java 21 stellt die FFM-API ({@code java.lang.foreign}) nur als Preview bereit; die native Anbindung läuft
 * daher über LWJGLs dynamische Aufrufschicht ({@link JNI}, {@link APIUtil#apiCreateLibrary(String)}), also ohne
 * zusätzliche Bibliothek. Je Plattform:</p>
 * <ul>
 *   <li><b>macOS:</b> {@code pthread_set_qos_class_self_np(QOS_CLASS_USER_INTERACTIVE)} aus {@code libSystem}.
 *   macOS erlaubt kein hartes Pinning (Apple Silicon verwirft {@code THREAD_AFFINITY_POLICY}); die QoS-Klasse
 *   steuert den Thread aber bevorzugt auf Performance-Cores → {@link Status#APPLIED_QOS_HINT}.</li>
 *   <li><b>Linux:</b> {@code sched_setaffinity(0, …)} aus {@code libc.so.6} mit der Maske der Kerne höchster
 *   Maximalfrequenz ({@code /sys/devices/system/cpu/cpu*}/{@code cpufreq/cpuinfo_max_freq}) → P-Cores auf
 *   Hybrid-CPUs; ohne Frequenzangaben alle Kerne → {@link Status#APPLIED_AFFINITY}.</li>
 *   <li><b>Windows:</b> {@code SetThreadAffinityMask(GetCurrentThread(), mask)} aus {@code kernel32}. Die Maske
 *   umfasst die ersten {@code min(64, n)} logischen Prozessoren der Prozessorgruppe (eine Erkennung der
 *   Effizienzklasse über CPU-Sets ist nicht implementiert) → {@link Status#APPLIED_AFFINITY}.</li>
 * </ul>
 *
 * <p>Fallback-Vertrag: {@link #pinCurrentThread(WorkerRole)} wirft <em>nie</em> eine Exception. Ist die native
 * Funktion nicht erreichbar oder schlägt der Aufruf fehl, liefert das {@link Result} einen der dokumentierten
 * Fallback-Status {@link Status#NATIVE_UNAVAILABLE}, {@link Status#CALL_FAILED}, {@link Status#UNSUPPORTED_PLATFORM}
 * oder {@link Status#DISABLED}; der Thread läuft dann unverändert weiter.</p>
 */
public final class ThreadAffinity {

    /** System-Property, mit {@code false} lassen sich alle nativen Aufrufe abschalten. */
    public static final String DISABLE_PROPERTY = "kagayaki.affinity";

    /** {@code QOS_CLASS_USER_INTERACTIVE} aus {@code <sys/qos.h>}. */
    static final int QOS_CLASS_USER_INTERACTIVE = 0x21;

    /** Größe eines {@code cpu_set_t} unter glibc (1024 Bits). */
    static final int LINUX_CPU_SET_BYTES = 128;

    private static final String MAC_LIBRARY = "/usr/lib/libSystem.B.dylib";
    private static final String LINUX_LIBRARY = "libc.so.6";
    private static final String WINDOWS_LIBRARY = "kernel32";

    /** Betriebssystemfamilie, für die ein Pfad gewählt wird. */
    public enum OsFamily {
        /** macOS (Darwin). */
        MACOS,
        /** Linux (glibc). */
        LINUX,
        /** Windows. */
        WINDOWS,
        /** Jede andere Plattform – immer {@link Status#UNSUPPORTED_PLATFORM}. */
        OTHER;

        /**
         * Ermittelt die Familie der laufenden JVM.
         *
         * @return erkannte Familie
         */
        public static OsFamily current() {
            return fromOsName(System.getProperty("os.name", ""));
        }

        /**
         * Ordnet einen {@code os.name}-Wert einer Familie zu.
         *
         * @param osName Wert von {@code os.name}
         * @return Familie
         */
        public static OsFamily fromOsName(String osName) {
            String n = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
            if (n.contains("mac") || n.contains("darwin")) {
                return MACOS;
            }
            if (n.contains("linux")) {
                return LINUX;
            }
            if (n.contains("windows")) {
                return WINDOWS;
            }
            return OTHER;
        }
    }

    /** Rolle des Worker-Threads; Audio und Render werden auf Performance-Cores gelenkt. */
    public enum WorkerRole {
        /** Audio-Mixer-/Callback-Thread. */
        AUDIO,
        /** Render-/Command-Submit-Thread. */
        RENDER
    }

    /** Ergebnisstatus eines Pinning-Versuchs. */
    public enum Status {
        /** Harte Affinitätsmaske gesetzt (Linux, Windows). */
        APPLIED_AFFINITY(true),
        /** QoS-Hint gesetzt, der Scheduler bevorzugt Performance-Cores (macOS). */
        APPLIED_QOS_HINT(true),
        /** Fallback: Bibliothek oder Symbol auf dieser Plattform nicht ladbar; Thread bleibt unverändert. */
        NATIVE_UNAVAILABLE(false),
        /** Fallback: nativer Aufruf lieferte einen Fehlercode (z. B. Container-Beschränkung); Thread unverändert. */
        CALL_FAILED(false),
        /** Fallback: Betriebssystem ohne Implementierung; Thread unverändert. */
        UNSUPPORTED_PLATFORM(false),
        /** Fallback: per {@value #DISABLE_PROPERTY}{@code =false} abgeschaltet; Thread unverändert. */
        DISABLED(false);

        private final boolean applied;

        Status(boolean applied) {
            this.applied = applied;
        }

        /**
         * Gibt an, ob der Status eine wirksame Zuordnung bedeutet.
         *
         * @return {@code true} für {@link #APPLIED_AFFINITY} und {@link #APPLIED_QOS_HINT}
         */
        public boolean applied() {
            return applied;
        }
    }

    /**
     * Ergebnis eines Pinning-Versuchs.
     *
     * @param platform Plattformpfad, der verwendet wurde
     * @param role     Worker-Rolle
     * @param status   Ergebnisstatus
     * @param detail   lesbare Begründung (Symbol, Fehlercode, Kernliste)
     */
    public record Result(OsFamily platform, WorkerRole role, Status status, String detail) {

        /**
         * Kanonischer Konstruktor mit Nullprüfung.
         *
         * @param platform Plattformpfad
         * @param role     Rolle
         * @param status   Status
         * @param detail   Begründung
         */
        public Result {
            Objects.requireNonNull(platform, "platform");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(status, "status");
            detail = detail == null ? "" : detail;
        }

        /**
         * Gibt an, ob die Zuordnung wirksam ist.
         *
         * @return {@code true}, wenn {@link Status#applied()}
         */
        public boolean applied() {
            return status.applied();
        }
    }

    private final OsFamily platform;

    /** Erzeugt eine Instanz für die laufende Plattform. */
    public ThreadAffinity() {
        this(OsFamily.current());
    }

    /**
     * Erzeugt eine Instanz für einen explizit gewählten Plattformpfad (Tests aller drei Zielplattformen).
     *
     * @param platform Plattformpfad
     */
    public ThreadAffinity(OsFamily platform) {
        this.platform = Objects.requireNonNull(platform, "platform");
    }

    /**
     * Liefert den gewählten Plattformpfad.
     *
     * @return Plattform
     */
    public OsFamily platform() {
        return platform;
    }

    /**
     * Ordnet den aufrufenden Thread den Performance-Cores zu. Wirft nie eine Exception.
     *
     * @param role Rolle des Threads
     * @return Ergebnis mit Status
     */
    public Result pinCurrentThread(WorkerRole role) {
        Objects.requireNonNull(role, "role");
        if ("false".equalsIgnoreCase(System.getProperty(DISABLE_PROPERTY, "true"))) {
            return new Result(platform, role, Status.DISABLED, DISABLE_PROPERTY + "=false");
        }
        try {
            return switch (platform) {
                case MACOS -> pinMac(role);
                case LINUX -> pinLinux(role);
                case WINDOWS -> pinWindows(role);
                case OTHER -> new Result(platform, role, Status.UNSUPPORTED_PLATFORM,
                        "keine Implementierung für " + System.getProperty("os.name"));
            };
        } catch (LinkageError | RuntimeException e) {
            return new Result(platform, role, Status.NATIVE_UNAVAILABLE, e.getClass().getSimpleName() + ": "
                    + e.getMessage());
        }
    }

    /**
     * Erzeugt eine {@link ThreadFactory}, deren Threads sich beim Start selbst pinnen.
     *
     * @param role       Rolle der Threads
     * @param namePrefix Präfix des Threadnamens
     * @param onPinned   Empfänger des Pinning-Ergebnisses je Thread (z. B. Logger), darf {@code null} sein
     * @return ThreadFactory für Daemon-Threads
     */
    public ThreadFactory threadFactory(WorkerRole role, String namePrefix, Consumer<Result> onPinned) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(namePrefix, "namePrefix");
        AtomicInteger counter = new AtomicInteger();
        return task -> {
            Thread t = new Thread(() -> {
                Result r = pinCurrentThread(role);
                if (onPinned != null) {
                    onPinned.accept(r);
                }
                task.run();
            }, namePrefix + "-" + counter.incrementAndGet());
            t.setDaemon(true);
            return t;
        };
    }

    private Result pinMac(WorkerRole role) {
        long fn = lookup(MAC_LIBRARY, "pthread_set_qos_class_self_np");
        if (fn == 0L) {
            return unavailable(role, MAC_LIBRARY + "!pthread_set_qos_class_self_np");
        }
        int rc = JNI.invokeI(QOS_CLASS_USER_INTERACTIVE, 0, fn);
        if (rc != 0) {
            return new Result(platform, role, Status.CALL_FAILED, "pthread_set_qos_class_self_np rc=" + rc);
        }
        return new Result(platform, role, Status.APPLIED_QOS_HINT, "QOS_CLASS_USER_INTERACTIVE");
    }

    private Result pinLinux(WorkerRole role) {
        long setFn = lookupLinux("sched_setaffinity");
        if (setFn == 0L) {
            return unavailable(role, LINUX_LIBRARY + "!sched_setaffinity");
        }
        Path cpuRoot = Path.of("/sys/devices/system/cpu");
        try (MemoryStack stack = MemoryStack.stackPush()) {
            List<Integer> allowed = null;
            long getFn = lookupLinux("sched_getaffinity");
            if (getFn != 0L) {
                ByteBuffer currentMask = stack.calloc(LINUX_CPU_SET_BYTES);
                if (JNI.invokePPI(0, (long) LINUX_CPU_SET_BYTES, MemoryUtil.memAddress(currentMask), getFn) == 0) {
                    List<Integer> parsed = cpusFromMask(currentMask, LINUX_CPU_SET_BYTES * 8);
                    if (!parsed.isEmpty()) {
                        allowed = parsed;
                    }
                }
            }
            List<Integer> cores = allowed != null
                    ? linuxPerformanceCores(cpuRoot, allowed)
                    : linuxPerformanceCores(cpuRoot, Runtime.getRuntime().availableProcessors());
            ByteBuffer mask = stack.calloc(LINUX_CPU_SET_BYTES);
            for (int cpu : cores) {
                if (cpu < LINUX_CPU_SET_BYTES * 8) {
                    int idx = cpu >>> 3;
                    mask.put(idx, (byte) (mask.get(idx) | (1 << (cpu & 7))));
                }
            }
            int rc = JNI.invokePPI(0, (long) LINUX_CPU_SET_BYTES, MemoryUtil.memAddress(mask), setFn);
            if (rc != 0) {
                return new Result(platform, role, Status.CALL_FAILED, "sched_setaffinity rc=" + rc);
            }
            return new Result(platform, role, Status.APPLIED_AFFINITY, "cpus=" + cores);
        }
    }

    private static long lookupLinux(String symbol) {
        long fn = lookup(LINUX_LIBRARY, symbol);
        return fn != 0L ? fn : lookup("libc", symbol);
    }

    static List<Integer> cpusFromMask(ByteBuffer mask, int maxBits) {
        List<Integer> cpus = new ArrayList<>();
        int bytes = Math.min(mask.capacity(), (maxBits + 7) >>> 3);
        for (int i = 0; i < bytes; i++) {
            int b = mask.get(i) & 0xFF;
            while (b != 0) {
                int bit = Integer.numberOfTrailingZeros(b);
                cpus.add((i << 3) + bit);
                b &= b - 1;
            }
        }
        return cpus;
    }

    private Result pinWindows(WorkerRole role) {
        long current = lookup(WINDOWS_LIBRARY, "GetCurrentThread");
        long setMask = lookup(WINDOWS_LIBRARY, "SetThreadAffinityMask");
        if (current == 0L || setMask == 0L) {
            return unavailable(role, WINDOWS_LIBRARY + "!SetThreadAffinityMask");
        }
        int n = Math.min(64, Runtime.getRuntime().availableProcessors());
        long mask = n >= 64 ? -1L : (1L << n) - 1L;
        long handle = JNI.invokeP(current);
        long previous = JNI.invokePPP(handle, mask, setMask);
        if (previous == 0L) {
            return new Result(platform, role, Status.CALL_FAILED, "SetThreadAffinityMask lieferte 0");
        }
        return new Result(platform, role, Status.APPLIED_AFFINITY, "mask=0x" + Long.toHexString(mask));
    }

    private Result unavailable(WorkerRole role, String symbol) {
        return new Result(platform, role, Status.NATIVE_UNAVAILABLE, symbol + " nicht auflösbar");
    }

    /**
     * Löst ein Symbol auf; liefert {@code 0}, wenn Bibliothek oder Symbol fehlen. Die Bibliothek bleibt geladen,
     * da die Symboladresse nur so gültig bleibt.
     */
    private static long lookup(String library, String symbol) {
        try {
            SharedLibrary lib = APIUtil.apiCreateLibrary(library);
            return APIUtil.apiGetFunctionAddressOptional(lib, symbol);
        } catch (LinkageError | RuntimeException e) {
            return 0L;
        }
    }

    /**
     * Ermittelt die Kerne mit der höchsten Maximalfrequenz aus einem {@code sysfs}-CPU-Verzeichnis.
     *
     * @param cpuRoot       z. B. {@code /sys/devices/system/cpu}
     * @param logicalCpus   Anzahl logischer CPUs
     * @return Kernindizes (alle, wenn keine Frequenzangaben lesbar sind)
     */
    static List<Integer> linuxPerformanceCores(Path cpuRoot, int logicalCpus) {
        List<Integer> candidates = new ArrayList<>(logicalCpus);
        for (int i = 0; i < logicalCpus; i++) {
            candidates.add(i);
        }
        return linuxPerformanceCores(cpuRoot, candidates);
    }

    static List<Integer> linuxPerformanceCores(Path cpuRoot, List<Integer> candidates) {
        long[] freq = new long[candidates.size()];
        long max = -1L;
        for (int i = 0; i < candidates.size(); i++) {
            int cpu = candidates.get(i);
            freq[i] = readLong(cpuRoot.resolve("cpu" + cpu).resolve("cpufreq").resolve("cpuinfo_max_freq"));
            max = Math.max(max, freq[i]);
        }
        List<Integer> cores = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            if (max <= 0L || freq[i] == max) {
                cores.add(candidates.get(i));
            }
        }
        return cores;
    }

    private static long readLong(Path file) {
        try {
            return Long.parseLong(Files.readString(file, StandardCharsets.US_ASCII).trim());
        } catch (IOException | NumberFormatException | SecurityException e) {
            return -1L;
        }
    }
}
