package de.swfdtf.graphics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;

/**
 * Device-Lost-Erkennung und Recovery ({@code #4648}): Fängt {@code VK_ERROR_DEVICE_LOST} während eines Frames,
 * schreibt einen {@link DeviceLostReport} mit dem letzten Pass-Namen (aus dem {@link BreadcrumbTrail}) in das
 * Crash-Verzeichnis und versucht erst eine Neuinitialisierung des Renderers, danach den OpenGL-Rückfall.
 */
public final class DeviceLostHandler {

    /** Ergebnisstatus eines Frames. */
    public enum Status {
        /** Frame lief fehlerfrei. */
        OK,
        /** Gerät verloren, Renderer wurde neu initialisiert. */
        RESTARTED,
        /** Gerät verloren, Neuinitialisierung scheiterte, OpenGL-Rückfall aktiv. */
        GL_FALLBACK,
        /** Gerät verloren und keine Wiederherstellung möglich. */
        FAILED
    }

    /**
     * Ergebnis eines Frames.
     *
     * @param status Status
     * @param report Report oder {@code null} bei {@link Status#OK}
     * @param reportFile geschriebene Report-Datei oder {@code null}
     */
    public record Outcome(Status status, DeviceLostReport report, Path reportFile) {
    }

    /** Steuerung des Renderers für die Wiederherstellung. */
    public interface RendererControl {

        /**
         * Zerstört das verlorene Gerät und baut Instanz, Gerät und Ressourcen neu auf.
         *
         * @throws VulkanDriver.VulkanException wenn das Gerät weiterhin nicht nutzbar ist
         */
        void reinitialize();

        /**
         * Schaltet auf den OpenGL-Renderer um.
         *
         * @return {@code true}, wenn ein Fallback verfügbar ist und aktiviert wurde
         */
        boolean activateGlFallback();
    }

    private final Path crashDirectory;
    private final BreadcrumbTrail trail;
    private final RendererControl control;
    private final int maxRestartAttempts;
    private int reportCounter;

    /**
     * Erzeugt den Handler.
     *
     * @param crashDirectory Verzeichnis für Reports
     * @param trail Breadcrumb-Marker der Pässe
     * @param control Renderer-Steuerung
     * @param maxRestartAttempts Zahl der Neuinitialisierungsversuche vor dem GL-Fallback (mindestens 0)
     */
    public DeviceLostHandler(Path crashDirectory, BreadcrumbTrail trail, RendererControl control,
                             int maxRestartAttempts) {
        this.crashDirectory = Objects.requireNonNull(crashDirectory, "crashDirectory");
        this.trail = Objects.requireNonNull(trail, "trail");
        this.control = Objects.requireNonNull(control, "control");
        this.maxRestartAttempts = Math.max(0, maxRestartAttempts);
    }

    /**
     * Prüft, ob eine Ausnahme einem {@code VK_ERROR_DEVICE_LOST} entspricht.
     *
     * @param error Ausnahme
     * @return {@code true} bei Geräteverlust (auch als Ursache verschachtelt)
     */
    public static boolean isDeviceLost(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof VulkanDriver.VulkanException && String.valueOf(t.getMessage())
                    .contains("VK_ERROR_DEVICE_LOST")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Führt einen Frame aus und behandelt einen Geräteverlust.
     *
     * @param frame Frame-Arbeit (die Pässe schreiben Marker in den Trail)
     * @return Ergebnis; andere Ausnahmen als Geräteverlust werden weitergereicht
     */
    public Outcome runFrame(Runnable frame) {
        try {
            frame.run();
            return new Outcome(Status.OK, null, null);
        } catch (RuntimeException e) {
            if (!isDeviceLost(e)) {
                throw e;
            }
            return recover(e);
        }
    }

    private Outcome recover(RuntimeException error) {
        String lastPass = trail.runningPass() != null ? trail.runningPass() : trail.lastCompletedPass();
        String lastCompleted = trail.lastCompletedPass();
        var markers = trail.recentMarkers();
        int attempts = 0;
        Status status = Status.FAILED;
        while (attempts < maxRestartAttempts) {
            attempts++;
            try {
                control.reinitialize();
                status = Status.RESTARTED;
                break;
            } catch (VulkanDriver.VulkanException again) {
                status = Status.FAILED;
            }
        }
        if (status != Status.RESTARTED && control.activateGlFallback()) {
            status = Status.GL_FALLBACK;
        }
        String recovery = switch (status) {
            case RESTARTED -> "RESTART";
            case GL_FALLBACK -> "GL_FALLBACK";
            default -> "NONE";
        };
        DeviceLostReport report = new DeviceLostReport(Instant.now(), String.valueOf(error.getMessage()), lastPass,
                lastCompleted, trail.backend(), markers, recovery, attempts);
        trail.reset();
        return new Outcome(status, report, write(report));
    }

    private Path write(DeviceLostReport report) {
        try {
            Files.createDirectories(crashDirectory);
            Path file = crashDirectory.resolve("device-lost-" + report.time().toEpochMilli() + "-"
                    + (reportCounter++) + ".txt");
            Files.writeString(file, report.toText(), StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
