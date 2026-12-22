package de.swfdtf.platform;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Verhindert Bildschirmschoner und Display-Sleep während Video-Cutscenes und Auto-Modus ({@code #5459}).
 *
 * <p>Unter macOS hält ein Kindprozess {@code caffeinate -d -i -w <pid>} die Assertion. Mit {@code -w} beendet er sich
 * selbst, sobald die JVM endet. Mehrere Halteanforderungen teilen sich einen Prozess; er endet erst mit der letzten
 * Freigabe. Unter Linux und Windows ist die Unterdrückung nicht umgesetzt; {@link #acquire()} ist dort ein No-op.
 * Nicht thread-sicher gegen gleichzeitiges Beenden der JVM, aber synchronisiert zwischen Threads.</p>
 */
public final class ScreenSaverInhibitor {

    /** Eine Halteanforderung; {@link #close()} gibt sie frei und ist idempotent. */
    public interface Hold extends AutoCloseable {

        /** Gibt die Halteanforderung frei. */
        @Override
        void close();
    }

    /** Startet einen Hintergrundprozess. */
    @FunctionalInterface
    public interface ProcessStarter {

        /**
         * Startet den Prozess.
         *
         * @param argv Befehl mit Argumenten
         * @return gestarteter Prozess
         * @throws IOException wenn der Start fehlschlägt
         */
        Process start(List<String> argv) throws IOException;
    }

    private final HostOs os;
    private final ProcessStarter starter;
    private int holds;
    private Process caffeinate;

    /**
     * Erzeugt den Inhibitor.
     *
     * @param os      Betriebssystem des Hosts
     * @param starter Prozessstart
     */
    public ScreenSaverInhibitor(HostOs os, ProcessStarter starter) {
        this.os = Objects.requireNonNull(os, "os");
        this.starter = Objects.requireNonNull(starter, "starter");
    }

    /**
     * Inhibitor für den laufenden Host mit echtem Prozessstart.
     *
     * @return Inhibitor
     */
    public static ScreenSaverInhibitor forHost() {
        return new ScreenSaverInhibitor(HostOs.current(), ScreenSaverInhibitor::startProcess);
    }

    /**
     * Befehl, der die Unterdrückung für den angegebenen Prozess hält.
     *
     * @param os  Betriebssystem
     * @param pid Prozess-ID der JVM, deren Ende den Befehl beendet
     * @return Befehl, leer wenn nicht unterstützt
     */
    public static List<String> command(HostOs os, long pid) {
        if (os != HostOs.MACOS) {
            return List.of();
        }
        return List.of("caffeinate", "-d", "-i", "-w", Long.toString(pid));
    }

    /**
     * Ob die Unterdrückung auf dem Host umgesetzt ist.
     *
     * @return {@code true} nur unter macOS
     */
    public boolean isSupported() {
        return os == HostOs.MACOS;
    }

    /**
     * Fordert die Unterdrückung an. Der erste Aufruf startet den Hintergrundprozess.
     *
     * @return Halteanforderung, die beim Schließen freigegeben wird
     * @throws IOException wenn der Hintergrundprozess nicht gestartet werden kann
     */
    public synchronized Hold acquire() throws IOException {
        if (!isSupported()) {
            return () -> { };
        }
        if (caffeinate == null) {
            caffeinate = starter.start(command(os, ProcessHandle.current().pid()));
        }
        holds++;
        AtomicBoolean released = new AtomicBoolean();
        return () -> {
            if (released.compareAndSet(false, true)) {
                release();
            }
        };
    }

    /**
     * Anzahl offener Halteanforderungen.
     *
     * @return Anzahl
     */
    public synchronized int activeHolds() {
        return holds;
    }

    /**
     * Ob gerade ein Hintergrundprozess die Unterdrückung hält.
     *
     * @return {@code true}, solange der Prozess lebt
     */
    public synchronized boolean isInhibiting() {
        return caffeinate != null && caffeinate.isAlive();
    }

    private synchronized void release() {
        holds--;
        if (holds == 0 && caffeinate != null) {
            caffeinate.destroy();
            caffeinate = null;
        }
    }

    private static Process startProcess(List<String> argv) throws IOException {
        return new ProcessBuilder(argv)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
    }
}
