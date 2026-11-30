package de.swfdtf.liveops;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Kind-Prozess für {@link CrashReporterTest}: installiert den Reporter, startet den Wächter und stürzt danach
 * gezielt ab.
 */
public final class CrashFixtureMain {

    private CrashFixtureMain() {
    }

    /**
     * Einstiegspunkt.
     *
     * @param args {@code <crashDir> <segv|jvm-crash|uncaught|clean>}
     * @throws Exception bei Fehlern
     */
    public static void main(String[] args) throws Exception {
        CrashReporter reporter = new CrashReporter(Path.of(args[0]));
        reporter.install();
        Process watchdog = reporter.startWatchdog();
        System.out.println("WATCHDOG_PID=" + watchdog.pid());
        System.out.flush();
        // Wächter-JVM hochfahren lassen, damit sie den Prozess sicher noch lebend antrifft.
        Thread.sleep(1500);
        switch (args[1]) {
            case "segv" -> {
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field f = unsafeClass.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                Object unsafe = f.get(null);
                Method getByte = unsafeClass.getMethod("getByte", long.class);
                getByte.invoke(unsafe, 0L);
                // Fallback, falls die JVM den Zugriff abgefangen hat: echtes SIGSEGV an sich selbst.
                new ProcessBuilder("kill", "-SEGV", Long.toString(ProcessHandle.current().pid())).start().waitFor();
                Thread.sleep(10_000);
            }
            case "jvm-crash" -> {
                List<long[]> hog = new ArrayList<>();
                while (true) {
                    hog.add(new long[1 << 20]);
                }
            }
            case "uncaught" -> throw new IllegalStateException("absichtlicher Testabsturz");
            default -> reporter.markCleanShutdown();
        }
    }
}
