package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Installiert und startet ein fertiges Debug-APK per ADB ({@code #5487}). Das APK selbst wird hier nicht gebaut.
 *
 * <p>Konfiguration aus {@code kagayaki.toml}, Abschnitt {@code [android]}: {@code application_id} (Pflicht),
 * {@code activity} (Standard {@code .MainActivity}), {@code apk} (Standard {@code dist/android/app-debug.apk}).</p>
 */
public final class AdbDeployTask {

    /** Zeitbudget für Geräteabfrage, Installation und Start zusammen. */
    public static final Duration BUDGET = Duration.ofSeconds(30);

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_.]+");

    private final String adb;
    private final Path apk;
    private final String applicationId;
    private final String activity;

    /**
     * Ergebnis einer Bereitstellung.
     *
     * @param success     ob das Spiel gestartet wurde
     * @param serial      Gerät oder leer
     * @param message     Meldung für die Anzeige
     * @param elapsedNanos Gesamtdauer
     */
    public record Result(boolean success, String serial, String message, long elapsedNanos) {
    }

    /**
     * Erzeugt eine Bereitstellung.
     *
     * @param adb           Pfad oder Name des {@code adb}-Programms
     * @param apk           Debug-APK
     * @param applicationId Paketname
     * @param activity      Start-Activity
     * @throws IllegalArgumentException bei Zeichen, die die Geräte-Shell deuten würde
     */
    public AdbDeployTask(String adb, Path apk, String applicationId, String activity) {
        this.adb = Objects.requireNonNull(adb, "adb");
        this.apk = Objects.requireNonNull(apk, "apk");
        if (!SAFE_NAME.matcher(applicationId).matches() || !SAFE_NAME.matcher(activity).matches()) {
            throw new IllegalArgumentException("Ungültiger Paket- oder Activity-Name");
        }
        this.applicationId = applicationId;
        this.activity = activity;
    }

    /**
     * Liest die Konfiguration eines Projekts.
     *
     * @param projectRoot Projektwurzel
     * @param adb         Pfad oder Name des {@code adb}-Programms
     * @return Bereitstellung
     * @throws IOException wenn die Konfiguration fehlt
     */
    public static AdbDeployTask fromProject(Path projectRoot, String adb) throws IOException {
        Path toml = projectRoot.resolve("kagayaki.toml");
        String text = Files.isRegularFile(toml) ? Files.readString(toml, StandardCharsets.UTF_8) : "";
        String id = setting(text, "android", "application_id", null);
        if (id == null) {
            throw new IOException("kagayaki.toml: [android] application_id fehlt");
        }
        String apk = setting(text, "android", "apk", "dist/android/app-debug.apk");
        return new AdbDeployTask(adb, projectRoot.resolve(apk), id,
                setting(text, "android", "activity", ".MainActivity"));
    }

    /**
     * {@code adb} aus {@code ANDROID_HOME}, sonst aus dem Suchpfad.
     *
     * @return Programm
     */
    public static String defaultAdb() {
        String home = System.getenv("ANDROID_HOME");
        if (home != null) {
            Path candidate = Path.of(home, "platform-tools", "adb");
            if (Files.isExecutable(candidate)) {
                return candidate.toString();
            }
        }
        return "adb";
    }

    /**
     * Installiert und startet die App; ein laufender Emulator wird bevorzugt. Blockiert höchstens {@link #BUDGET}.
     *
     * @return Ergebnis
     */
    public Result run() {
        long start = System.nanoTime();
        long deadline = start + BUDGET.toNanos();
        String serial = "";
        try {
            if (!Files.isRegularFile(apk)) {
                return new Result(false, serial, "APK fehlt: " + apk, System.nanoTime() - start);
            }
            List<String> devices = exec(deadline, "devices").lines()
                    .filter(l -> l.endsWith("\tdevice")).map(l -> l.substring(0, l.indexOf('\t'))).toList();
            if (devices.isEmpty()) {
                return new Result(false, serial, "Kein Gerät oder Emulator angeschlossen",
                        System.nanoTime() - start);
            }
            serial = devices.stream().filter(d -> d.startsWith("emulator-")).findFirst().orElse(devices.get(0));
            String installed = exec(deadline, "-s", serial, "install", "-r", "-t", apk.toString());
            if (!installed.contains("Success")) {
                return new Result(false, serial, "Installation fehlgeschlagen: " + installed.strip(),
                        System.nanoTime() - start);
            }
            String started = exec(deadline, "-s", serial, "shell", "am", "start", "-n",
                    applicationId + "/" + activity);
            boolean ok = !started.contains("Error");
            return new Result(ok, serial, ok ? "Gestartet auf " + serial : "Start fehlgeschlagen: " + started.strip(),
                    System.nanoTime() - start);
        } catch (IOException ex) {
            return new Result(false, serial, "ADB: " + ex.getMessage(), System.nanoTime() - start);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return new Result(false, serial, "Abgebrochen", System.nanoTime() - start);
        }
    }

    private String exec(long deadline, String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(adb);
        command.addAll(List.of(args));
        // Ausgabe in eine Datei, damit ein hängender Prozess nicht beim Lesen blockiert.
        Path output = Files.createTempFile("adb", ".log");
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(output.toFile()).start();
            if (!process.waitFor(Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                process.destroyForcibly();
                throw new IOException("Zeitbudget von " + BUDGET.toSeconds() + " s überschritten");
            }
            String text = new String(Files.readAllBytes(output), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("adb " + args[0] + " meldet " + process.exitValue() + ": " + text.strip());
            }
            return text;
        } finally {
            Files.deleteIfExists(output);
        }
    }

    /**
     * Liest einen Textwert aus einem Abschnitt von {@code kagayaki.toml}.
     *
     * @param toml     Dateiinhalt
     * @param section  Abschnittsname ohne Klammern, z. B. {@code android} oder {@code platform.android}
     * @param key      Schlüssel
     * @param fallback Wert, wenn der Schlüssel fehlt
     * @return Wert oder {@code fallback}
     */
    static String setting(String toml, String section, String key, String fallback) {
        boolean inSection = false;
        Pattern entry = Pattern.compile(Pattern.quote(key) + "\\s*=\\s*\"([^\"]*)\"\\s*(#.*)?");
        for (String raw : toml.split("\n")) {
            String line = raw.strip();
            if (line.startsWith("[")) {
                inSection = line.equals("[" + section + "]");
            } else if (inSection) {
                Matcher matcher = entry.matcher(line);
                if (matcher.matches()) {
                    return matcher.group(1);
                }
            }
        }
        return fallback;
    }
}
