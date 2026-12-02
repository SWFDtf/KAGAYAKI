package de.swfdtf.assets;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Gekapselte Prozessbrücke zu {@code ffmpeg} und {@code ffprobe} ({@code #5638}, {@code #5637}).
 *
 * <p>Es werden nur Argumentlisten ohne Shell übergeben (keine Injektion über Dateinamen). Jeder Aufruf hat ein
 * Zeitlimit; bei Überschreitung wird der Prozessbaum beendet. Die Ausgabe (stdout und stderr gemeinsam) wird
 * parallel gelesen, damit volle Pipes den Prozess nicht blockieren, und auf {@value #MAX_OUTPUT} Byte begrenzt.
 * Die Programme werden über {@code -Dkagayaki.ffmpeg=<pfad>}, die Umgebungsvariable {@code KAGAYAKI_FFMPEG},
 * den {@code PATH} oder übliche Installationsorte gefunden; ist keines vorhanden, meldet
 * {@link #isAvailable()} {@code false}.</p>
 */
public final class FfmpegBridge {

    /** Name der Systemeigenschaft mit dem Pfad zu {@code ffmpeg}. */
    public static final String PROPERTY = "kagayaki.ffmpeg";

    /** Name der Umgebungsvariable mit dem Pfad zu {@code ffmpeg}. */
    public static final String ENVIRONMENT = "KAGAYAKI_FFMPEG";

    /** Obergrenze der gelesenen Prozessausgabe in Byte. */
    public static final int MAX_OUTPUT = 8 * 1024 * 1024;

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(10);
    private static final List<String> SEARCH_DIRS = List.of("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin");

    /**
     * Ergebnis eines Prozesslaufs.
     *
     * @param exitCode Exitcode ({@code -1} bei Zeitüberschreitung)
     * @param output stdout und stderr gemeinsam (UTF-8, auf {@link #MAX_OUTPUT} begrenzt)
     * @param timedOut {@code true}, wenn das Zeitlimit den Prozess beendet hat
     */
    public record Result(int exitCode, String output, boolean timedOut) {

        /**
         * Prüft den Erfolg.
         *
         * @return {@code true} bei Exitcode 0 ohne Zeitüberschreitung
         */
        public boolean success() {
            return exitCode == 0 && !timedOut;
        }
    }

    private final String ffmpeg;
    private final String ffprobe;
    private final Duration timeout;
    private Boolean available;

    /**
     * Erzeugt eine Brücke mit expliziten Programmen.
     *
     * @param ffmpeg Pfad oder Name von {@code ffmpeg} ({@code null} = nicht vorhanden)
     * @param ffprobe Pfad oder Name von {@code ffprobe} ({@code null} = nicht vorhanden)
     * @param timeout Zeitlimit je Aufruf
     */
    public FfmpegBridge(String ffmpeg, String ffprobe, Duration timeout) {
        this.ffmpeg = ffmpeg;
        this.ffprobe = ffprobe;
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    /**
     * Sucht {@code ffmpeg} und {@code ffprobe} in Systemeigenschaft, Umgebung, {@code PATH} und
     * Standardverzeichnissen.
     *
     * @return Brücke (ggf. ohne verfügbare Programme)
     */
    public static FfmpegBridge discover() {
        String configured = System.getProperty(PROPERTY, System.getenv(ENVIRONMENT));
        String exe = configured != null && !configured.isBlank() ? configured : locate("ffmpeg");
        String probe = null;
        if (exe != null) {
            Path sibling = Path.of(exe).resolveSibling("ffprobe");
            probe = Files.isExecutable(sibling) ? sibling.toString() : locate("ffprobe");
        }
        return new FfmpegBridge(exe, probe, DEFAULT_TIMEOUT);
    }

    private static String locate(String name) {
        List<String> dirs = new ArrayList<>();
        String path = System.getenv("PATH");
        if (path != null) {
            for (String dir : path.split(File.pathSeparator)) {
                if (!dir.isBlank()) {
                    dirs.add(dir);
                }
            }
        }
        dirs.addAll(SEARCH_DIRS);
        for (String dir : dirs) {
            Path candidate = Path.of(dir, name);
            if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                return candidate.toString();
            }
        }
        return null;
    }

    /**
     * Prüft einmalig, ob {@code ffmpeg} und {@code ffprobe} startbar sind.
     *
     * @return {@code true}, wenn beide Programme {@code -version} erfolgreich melden
     */
    public synchronized boolean isAvailable() {
        if (available == null) {
            available = ffmpeg != null && ffprobe != null
                    && run(List.of(ffmpeg, "-hide_banner", "-version")).success()
                    && run(List.of(ffprobe, "-hide_banner", "-version")).success();
        }
        return available;
    }

    /**
     * Prüft, ob ein Encoder im {@code ffmpeg} verfügbar ist.
     *
     * @param encoder Encodername, z. B. {@code libvpx-vp9}
     * @return {@code true}, wenn der Encoder gelistet ist
     */
    public boolean hasEncoder(String encoder) {
        if (!isAvailable()) {
            return false;
        }
        Result result = run(List.of(ffmpeg, "-hide_banner", "-encoders"));
        if (!result.success()) {
            return false;
        }
        for (String line : result.output().split("\n")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length > 1 && parts[1].equals(encoder)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Führt {@code ffmpeg} mit den Argumenten aus (ergänzt {@code -hide_banner -nostdin -y}).
     *
     * @param args Argumente ohne Programmnamen
     * @return Ergebnis
     * @throws IllegalStateException wenn {@code ffmpeg} nicht verfügbar ist
     */
    public Result ffmpeg(List<String> args) {
        requireAvailable();
        List<String> command = new ArrayList<>(List.of(ffmpeg, "-hide_banner", "-nostdin", "-y"));
        command.addAll(args);
        return run(command);
    }

    /**
     * Führt {@code ffprobe} mit den Argumenten aus.
     *
     * @param args Argumente ohne Programmnamen
     * @return Ergebnis
     * @throws IllegalStateException wenn {@code ffprobe} nicht verfügbar ist
     */
    public Result ffprobe(List<String> args) {
        requireAvailable();
        List<String> command = new ArrayList<>(List.of(ffprobe, "-hide_banner"));
        command.addAll(args);
        return run(command);
    }

    /**
     * Liest die mittlere Bildrate des ersten Videostroms.
     *
     * @param video Videodatei
     * @return Bildrate in Hz
     * @throws IllegalArgumentException wenn kein Videostrom gefunden wird
     */
    public double frameRate(Path video) {
        Result result = ffprobe(List.of("-v", "error", "-select_streams", "v:0", "-show_entries",
                "stream=r_frame_rate", "-of", "csv=p=0", video.toString()));
        String line = result.output().trim().split("\n")[0].trim();
        String[] parts = line.split("/");
        try {
            double rate = parts.length == 2
                    ? Double.parseDouble(parts[0]) / Double.parseDouble(parts[1])
                    : Double.parseDouble(parts[0]);
            if (!result.success() || !(rate > 0.0) || !Double.isFinite(rate)) {
                throw new NumberFormatException(line);
            }
            return rate;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Kein lesbarer Videostrom: " + result.output().trim(), e);
        }
    }

    /**
     * Liefert die Zeitstempel aller Keyframes des ersten Videostroms (Pakete mit Flag {@code K}).
     *
     * @param video Videodatei
     * @return Keyframe-Zeiten in Sekunden, aufsteigend
     * @throws IllegalArgumentException wenn die Datei nicht lesbar ist
     */
    public List<Double> keyframeTimes(Path video) {
        Result result = ffprobe(List.of("-v", "error", "-select_streams", "v:0", "-show_entries",
                "packet=pts_time,flags", "-of", "csv=p=0", video.toString()));
        if (!result.success()) {
            throw new IllegalArgumentException("ffprobe fehlgeschlagen: " + result.output().trim());
        }
        List<Double> times = new ArrayList<>();
        for (String line : result.output().split("\n")) {
            String[] cols = line.trim().split(",");
            if (cols.length == 2 && cols[1].contains("K") && !cols[0].equals("N/A")) {
                times.add(Double.parseDouble(cols[0]));
            }
        }
        times.sort(Double::compare);
        return times;
    }

    private void requireAvailable() {
        if (!isAvailable()) {
            throw new IllegalStateException("ffmpeg/ffprobe nicht verfügbar (-D" + PROPERTY + " oder "
                    + ENVIRONMENT + " setzen)");
        }
    }

    private Result run(List<String> command) {
        Process process;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
        } catch (IOException e) {
            return new Result(-1, "Start fehlgeschlagen: " + e.getMessage(), false);
        }
        CompletableFuture<byte[]> reader = CompletableFuture.supplyAsync(() -> drain(process.getInputStream()));
        try {
            boolean done = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!done) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
            String output = new String(reader.get(10, TimeUnit.SECONDS), StandardCharsets.UTF_8);
            return done ? new Result(process.exitValue(), output, false) : new Result(-1, output, true);
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return new Result(-1, "Unterbrochen", false);
        } catch (ExecutionException | TimeoutException e) {
            process.destroyForcibly();
            return new Result(-1, "Ausgabe nicht lesbar: " + e.getMessage(), false);
        }
    }

    private static byte[] drain(InputStream in) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try (in) {
            int n;
            while ((n = in.read(buffer)) > 0) {
                int room = MAX_OUTPUT - out.size();
                if (room > 0) {
                    out.write(buffer, 0, Math.min(n, room));
                }
            }
        } catch (IOException ignored) {
            // Prozess wurde beendet; bis dahin gelesene Ausgabe genügt.
        }
        return out.toByteArray();
    }
}
