package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Gerätescreenshot per Fernzugriff ({@code #5586}), der prüfbare Teil ohne Studio-Oberfläche. Ein Aufruf nimmt
 * per {@code adb -s <serial> exec-out screencap -p} ein PNG auf und legt es unter {@code <Projekt>/screenshots/}
 * ab. Der Befehlsrunner ist austauschbar, damit Tests ohne Gerät laufen.
 *
 * <p>Die Klasse ist nicht über einen Klick im Studio verdrahtet; das Akzeptanzkriterium der 3-Sekunden-Grenze
 * misst {@link Capture#withinBudget()} nur für den Aufruf selbst.</p>
 */
public final class DeviceScreenshotService {

    /** Zeitbudget für einen Screenshot. */
    public static final Duration BUDGET = Duration.ofSeconds(3);

    private static final Pattern SAFE_SERIAL = Pattern.compile("[A-Za-z0-9._:-]+");
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private DeviceScreenshotService() {
    }

    /**
     * Führt einen Befehl aus und liefert dessen Standardausgabe als Bytes.
     */
    @FunctionalInterface
    public interface CommandRunner {

        /**
         * Führt den Befehl aus.
         *
         * @param command Programm und Argumente
         * @return Standardausgabe in Rohform
         * @throws IOException wenn der Befehl nicht ausgeführt werden kann oder fehlschlägt
         */
        byte[] run(List<String> command) throws IOException;
    }

    /**
     * Ergebnis einer Aufnahme.
     *
     * @param file          abgelegte PNG-Datei
     * @param elapsedMillis Dauer des Aufrufs in Millisekunden
     * @param withinBudget  ob der Aufruf das Zeitbudget von {@link #BUDGET} eingehalten hat
     */
    public record Capture(Path file, long elapsedMillis, boolean withinBudget) {
    }

    /**
     * Nimmt einen Screenshot auf und legt ihn im Projekt ab.
     *
     * @param projectRoot Projektwurzel; die Datei landet in {@code screenshots/}
     * @param adb         Pfad oder Name des {@code adb}-Programms
     * @param serial      Geräteseriennummer, nur {@code [A-Za-z0-9._:-]}
     * @param runner      Befehlsrunner, z. B. {@link #processRunner()}
     * @return Ergebnis mit Dateipfad und Dauer
     * @throws IOException              wenn der Befehl fehlschlägt oder keine PNG-Daten liefert
     * @throws IllegalArgumentException wenn die Seriennummer unzulässige Zeichen enthält
     */
    public static Capture capture(Path projectRoot, String adb, String serial, CommandRunner runner)
            throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(adb, "adb");
        Objects.requireNonNull(runner, "runner");
        if (serial == null || !SAFE_SERIAL.matcher(serial).matches()) {
            throw new IllegalArgumentException("Ungültige Seriennummer: " + serial);
        }
        long start = System.nanoTime();
        byte[] png = runner.run(List.of(adb, "-s", serial, "exec-out", "screencap", "-p"));
        if (png.length < PNG_SIGNATURE.length || !Arrays.equals(Arrays.copyOf(png, PNG_SIGNATURE.length),
                PNG_SIGNATURE)) {
            throw new IOException("Gerät " + serial + " hat keine PNG-Daten geliefert");
        }
        Path directory = Files.createDirectories(projectRoot.resolve("screenshots"));
        Path file = directory.resolve(serial + "-" + System.currentTimeMillis() + ".png");
        Files.write(file, png, StandardOpenOption.CREATE_NEW);
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        return new Capture(file, elapsedMillis, elapsedMillis <= BUDGET.toMillis());
    }

    /**
     * Befehlsrunner, der echte Prozesse startet und die Standardausgabe einliest.
     *
     * @return Runner für {@link #capture}
     */
    public static CommandRunner processRunner() {
        return command -> {
            // Ausgabe in eine Datei, damit ein hängender Prozess nicht beim Lesen blockiert.
            Path output = Files.createTempFile("screencap", ".png");
            try {
                Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD)
                        .redirectOutput(output.toFile()).start();
                if (!process.waitFor(BUDGET.toMillis(), TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                    throw new IOException("Zeitbudget von " + BUDGET.toSeconds() + " s überschritten");
                }
                if (process.exitValue() != 0) {
                    throw new IOException("Befehl endete mit Code " + process.exitValue());
                }
                return Files.readAllBytes(output);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IOException("Screenshot abgebrochen", ex);
            } finally {
                Files.deleteIfExists(output);
            }
        };
    }
}
