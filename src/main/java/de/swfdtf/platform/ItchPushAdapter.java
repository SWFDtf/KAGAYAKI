package de.swfdtf.platform;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * itch.io-Push-Adapter für {@code butler} ({@code #2838}): ermittelt den Ziel-Channel
 * ({@link ItchChannel}), erzeugt das {@code .itch.toml}-Manifest ({@link ItchManifest}), validiert es und prüft
 * den Build-Ordner mit {@code butler validate}, bevor {@code butler push} läuft.
 *
 * <p>CLI-Argumente ({@link #run}): {@code --dir <Build-Ordner> --launch <relativer Startpfad> --user <itch-Nutzer>
 * --game <Spiel> [--target <os>-<arch>] [--version <Version>] [--dry-run]}. Mit {@code --dry-run} entsteht das
 * Manifest, {@code butler validate} wird ausgeführt und der geplante {@code butler push}-Aufruf nur ausgegeben.
 * Exit-Codes: {@code 0} Erfolg, {@code 1} ungültige Argumente oder Manifest, {@code 2} {@code butler validate}
 * fehlgeschlagen, {@code 3} {@code butler} nicht startbar, sonst der Exit-Code von {@code butler push}.</p>
 */
public final class ItchPushAdapter {

    /**
     * Ergebnis eines {@code butler}-Aufrufs.
     *
     * @param exitCode Exit-Code
     * @param output   Ausgabe
     */
    public record ButlerResult(int exitCode, String output) {
    }

    /** Führt {@code butler} aus (austauschbar für Tests). */
    @FunctionalInterface
    public interface ButlerClient {

        /**
         * Führt {@code butler} mit Argumenten aus.
         *
         * @param arguments Argumente ohne den Programmnamen
         * @return Exit-Code und Ausgabe
         * @throws IOException wenn {@code butler} nicht gestartet werden kann
         */
        ButlerResult run(List<String> arguments) throws IOException;
    }

    private final ButlerClient butler;

    /**
     * Erzeugt den Adapter.
     *
     * @param butler {@code butler}-Client
     */
    public ItchPushAdapter(ButlerClient butler) {
        this.butler = butler;
    }

    /**
     * Erzeugt einen Client, der die ausführbare Datei {@code butler} als Prozess startet.
     *
     * @param executable Programmname oder Pfad (z. B. {@code butler})
     * @return Client
     */
    public static ButlerClient processClient(String executable) {
        return arguments -> {
            List<String> command = new ArrayList<>();
            command.add(executable);
            command.addAll(arguments);
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            try {
                String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (!process.waitFor(5, TimeUnit.MINUTES)) {
                    process.destroyForcibly();
                    return new ButlerResult(124, output + "\nZeitüberschreitung");
                }
                return new ButlerResult(process.exitValue(), output);
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
                throw new IOException("unterbrochen", e);
            }
        };
    }

    /**
     * Führt die CLI aus.
     *
     * @param args Kommandozeilenargumente
     * @param out  Ausgabe
     * @return Exit-Code
     */
    public int run(String[] args, PrintStream out) {
        String dir = null;
        String launch = null;
        String user = null;
        String game = null;
        String target = null;
        String version = null;
        boolean dryRun = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--dry-run" -> dryRun = true;
                case "--dir", "--launch", "--user", "--game", "--target", "--version" -> {
                    if (i + 1 >= args.length) {
                        out.println("Fehlender Wert für " + args[i]);
                        return 1;
                    }
                    String value = args[++i];
                    switch (args[i - 1]) {
                        case "--dir" -> dir = value;
                        case "--launch" -> launch = value;
                        case "--user" -> user = value;
                        case "--game" -> game = value;
                        case "--target" -> target = value;
                        default -> version = value;
                    }
                }
                default -> {
                    out.println("Unbekanntes Argument: " + args[i]);
                    return 1;
                }
            }
        }
        if (dir == null || launch == null || user == null || game == null) {
            out.println("Benötigt: --dir, --launch, --user, --game");
            return 1;
        }
        if (!user.matches("[A-Za-z0-9_-]+") || !game.matches("[A-Za-z0-9_-]+")) {
            out.println("--user und --game dürfen nur [A-Za-z0-9_-] enthalten");
            return 1;
        }
        Path buildDir = Path.of(dir);
        ItchChannel channel;
        String manifest;
        try {
            channel = target == null ? ItchChannel.host() : ItchChannel.fromTriple(target);
            manifest = ItchManifest.generate(channel, launch);
        } catch (IllegalArgumentException e) {
            out.println(e.getMessage());
            return 1;
        }
        List<String> errors = ItchManifest.validate(manifest, buildDir);
        if (!errors.isEmpty()) {
            errors.forEach(out::println);
            return 1;
        }
        try {
            Files.writeString(buildDir.resolve(ItchManifest.FILE_NAME), manifest, StandardCharsets.UTF_8);
        } catch (IOException e) {
            out.println("Manifest nicht schreibbar: " + e.getMessage());
            return 1;
        }
        out.println("Channel: " + channel.name() + ", Manifest: " + buildDir.resolve(ItchManifest.FILE_NAME));
        try {
            ButlerResult validation = butler.run(List.of("validate", buildDir.toString()));
            out.print(validation.output());
            if (validation.exitCode() != 0) {
                out.println("butler validate fehlgeschlagen (Exit " + validation.exitCode() + ")");
                return 2;
            }
            List<String> push = new ArrayList<>(List.of("push", buildDir.toString(),
                    user + "/" + game + ":" + channel.name()));
            if (version != null) {
                push.add("--userversion");
                push.add(version);
            }
            if (dryRun) {
                out.println("[dry-run] butler " + String.join(" ", push));
                return 0;
            }
            ButlerResult pushed = butler.run(push);
            out.print(pushed.output());
            return pushed.exitCode();
        } catch (IOException e) {
            out.println("butler nicht startbar: " + e.getMessage());
            return 3;
        }
    }
}
