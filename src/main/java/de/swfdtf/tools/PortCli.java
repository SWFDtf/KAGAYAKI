package de.swfdtf.tools;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Portierungs-Befehl {@code port} ({@code #5571}) ohne Studio-Oberfläche: Zielwahl, Linter und, mit
 * {@code --run}, Installation und Start per ADB.
 *
 * <p>Aufruf: {@code StudioCliRunner port <projectDir> --target android [--run] [--adb <pfad>]}. Der APK-Build
 * ist nicht Teil dieses Befehls; das APK muss unter {@code [android] apk} in {@code kagayaki.toml} liegen.</p>
 */
public final class PortCli {

    /** Ziele, die dieser Befehl bereitstellen kann. */
    public static final List<String> TARGETS = List.of("android");

    private PortCli() {
    }

    /**
     * Führt den Befehl aus.
     *
     * @param projectDir Projektverzeichnis
     * @param args       Optionen nach dem Projektverzeichnis
     * @param out        Ausgabe
     * @param err        Fehlerausgabe
     * @return {@code 0} bei Erfolg, {@code 1} bei Lint- oder Geräte-Fehlern, {@code 2} bei falscher Verwendung
     * @throws IOException wenn {@code kagayaki.toml} keine gültige {@code [android]}-Konfiguration hat
     */
    public static int run(Path projectDir, String[] args, PrintStream out, PrintStream err) throws IOException {
        Objects.requireNonNull(projectDir, "projectDir");
        String target = null;
        String adb = AdbDeployTask.defaultAdb();
        boolean deploy = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--target" -> {
                    if (i + 1 >= args.length) {
                        err.println("Option --target braucht ein Ziel");
                        return 2;
                    }
                    target = args[++i];
                }
                case "--adb" -> {
                    if (i + 1 >= args.length) {
                        err.println("Option --adb braucht einen Pfad");
                        return 2;
                    }
                    adb = args[++i];
                }
                case "--run" -> deploy = true;
                default -> {
                    err.println("Unbekannte Option: " + args[i]);
                    return 2;
                }
            }
        }
        if (target == null) {
            err.println("Usage: port <projectDir> --target <" + String.join("|", TARGETS) + "> [--run] [--adb <pfad>]");
            return 2;
        }
        if (!TARGETS.contains(target)) {
            err.println("Ziel nicht unterstützt: " + target + " (verfügbar: " + String.join(", ", TARGETS) + ")");
            return 2;
        }
        VJavaLinter.LintReport report = VJavaLinter.lint(projectDir);
        out.println("Lint: errors=" + report.errorCount() + ", warnings=" + report.warningCount());
        if (report.hasErrors()) {
            err.println("Port abgebrochen: Lint-Fehler");
            return 1;
        }
        if (!deploy) {
            out.println("Ziel " + target + " bereit; ohne --run kein Gerätestart");
            return 0;
        }
        AdbDeployTask.Result result = AdbDeployTask.fromProject(projectDir, adb).run();
        out.println(result.message());
        if (!result.success()) {
            err.println("Port fehlgeschlagen");
            return 1;
        }
        return 0;
    }
}
