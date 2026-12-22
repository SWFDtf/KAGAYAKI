package de.swfdtf.platform;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Systembenachrichtigungen für abgeschlossene Builds ({@code #5458}).
 *
 * <p>macOS nutzt {@code osascript}, Linux {@code notify-send} (libnotify). Der Titel und der Text werden als
 * Prozessargumente übergeben und nie in den Skripttext eingesetzt. Eine Meldung wird nur bei erfolgreichem Build
 * gesendet. Windows-Toasts sind nicht umgesetzt ({@link #commandFor} liefert dort leer).</p>
 */
public final class DesktopNotifier {

    /** Anzeigename in Benachrichtigungen. */
    public static final String APP_NAME = "KAGAYAKI";

    private static final long RUN_TIMEOUT_SECONDS = 10L;

    /** Führt einen Befehl aus und liefert den Exit-Code (-1 bei Zeitüberschreitung). */
    @FunctionalInterface
    public interface CommandRunner {

        /**
         * Führt den Befehl aus.
         *
         * @param argv Befehl mit Argumenten
         * @return Exit-Code
         * @throws IOException          wenn der Befehl nicht gestartet werden kann
         * @throws InterruptedException wenn das Warten unterbrochen wird
         */
        int run(List<String> argv) throws IOException, InterruptedException;
    }

    private final HostOs os;
    private final CommandRunner runner;

    /**
     * Erzeugt den Notifier.
     *
     * @param os     Betriebssystem des Hosts
     * @param runner Befehlsausführung
     */
    public DesktopNotifier(HostOs os, CommandRunner runner) {
        this.os = Objects.requireNonNull(os, "os");
        this.runner = Objects.requireNonNull(runner, "runner");
    }

    /**
     * Notifier für den laufenden Host mit echtem Prozessstart.
     *
     * @return Notifier
     */
    public static DesktopNotifier forHost() {
        return new DesktopNotifier(HostOs.current(), DesktopNotifier::runProcess);
    }

    /**
     * Baut den Befehl für eine Benachrichtigung.
     *
     * @param os    Betriebssystem
     * @param title Titel (wird als Argument übergeben)
     * @param body  Text (wird als Argument übergeben)
     * @return Befehl, oder leer, wenn das System nicht unterstützt wird
     */
    public static Optional<List<String>> commandFor(HostOs os, String title, String body) {
        return switch (os) {
            case MACOS -> Optional.of(List.of("osascript",
                    "-e", "on run argv",
                    "-e", "display notification (item 2 of argv) with title (item 1 of argv)",
                    "-e", "end run",
                    title, body));
            case LINUX -> Optional.of(List.of("notify-send", "--app-name=" + APP_NAME, title, body));
            case WINDOWS, OTHER -> Optional.empty();
        };
    }

    /**
     * Meldet einen abgeschlossenen Build. Bei fehlgeschlagenem Build wird nichts gesendet.
     *
     * @param projectName Projektname
     * @param success     {@code true}, wenn der Build erfolgreich war
     * @return {@code true}, wenn der Befehl erfolgreich (Exit-Code 0) beendet wurde
     */
    public boolean notifyBuildFinished(String projectName, boolean success) {
        if (!success) {
            return false;
        }
        return send(APP_NAME, "Build erfolgreich: " + projectName);
    }

    /**
     * Sendet eine Benachrichtigung. Ein Exit-Code 0 belegt nur die Übergabe an das System, nicht das Erscheinen.
     *
     * @param title Titel
     * @param body  Text
     * @return {@code true}, wenn der Befehl mit Exit-Code 0 endete
     */
    public boolean send(String title, String body) {
        Optional<List<String>> command = commandFor(os, title, body);
        if (command.isEmpty()) {
            return false;
        }
        try {
            return runner.run(command.get()) == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static int runProcess(List<String> argv) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(argv)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        if (!process.waitFor(RUN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return -1;
        }
        return process.exitValue();
    }
}
