package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Native Betriebssystem-Dateidialoge ohne eigene Bibliothek ({@code #5454}).
 *
 * <p>Statt LWJGL-tinyfd (neue Abhängigkeit) startet die Klasse die Dialogwerkzeuge des Systems als Prozess:
 * {@code osascript} (macOS, Cocoa-Dialog), {@code powershell} mit {@code System.Windows.Forms} (Windows) sowie
 * {@code zenity} oder {@code kdialog} (Linux). Der Dateifilter wird an den Dialog übergeben, sodass dieser nur
 * passende Dateien zur Auswahl anbietet.</p>
 */
public final class NativeFileDialog implements FileDialog {

    /** Betriebssystemfamilie. */
    public enum Os {
        /** macOS. */
        MACOS,
        /** Windows. */
        WINDOWS,
        /** Linux und andere Unix-Systeme. */
        LINUX;

        /**
         * Bestimmt die Familie aus {@code os.name}.
         *
         * @param osName Wert von {@code os.name}
         * @return Familie
         */
        public static Os of(String osName) {
            String n = osName.toLowerCase(Locale.ROOT);
            if (n.contains("mac") || n.contains("darwin")) {
                return MACOS;
            }
            return n.contains("win") ? WINDOWS : LINUX;
        }

        /**
         * Liefert die Familie des laufenden Systems.
         *
         * @return Familie
         */
        public static Os current() {
            return of(System.getProperty("os.name", ""));
        }
    }

    /**
     * Ergebnis eines Dialogprozesses.
     *
     * @param exitCode Exit-Code
     * @param stdout   Standardausgabe
     */
    public record ProcessResult(int exitCode, String stdout) {
    }

    /** Startet einen Prozess und wartet auf sein Ende. */
    @FunctionalInterface
    public interface Runner {

        /**
         * Führt das Kommando aus.
         *
         * @param command Kommando mit Argumenten
         * @return Exit-Code und Ausgabe
         * @throws IOException wenn der Prozess nicht startet
         */
        ProcessResult run(List<String> command) throws IOException;
    }

    private enum Mode { OPEN, SAVE, DIRECTORY }

    private final Os os;
    private final Runner runner;
    private final Predicate<String> toolAvailable;

    /**
     * Erzeugt einen Dialog für das laufende System.
     */
    public NativeFileDialog() {
        this(Os.current(), NativeFileDialog::runProcess, NativeFileDialog::onPath);
    }

    /**
     * Erzeugt einen Dialog mit austauschbarem Prozessstart (Tests).
     *
     * @param os            Betriebssystemfamilie
     * @param runner        Prozessstart
     * @param toolAvailable prüft, ob ein Programm im Suchpfad liegt
     */
    public NativeFileDialog(Os os, Runner runner, Predicate<String> toolAvailable) {
        this.os = Objects.requireNonNull(os, "os");
        this.runner = Objects.requireNonNull(runner, "runner");
        this.toolAvailable = Objects.requireNonNull(toolAvailable, "toolAvailable");
    }

    @Override
    public Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter) throws IOException {
        return show(Mode.OPEN, title, startDir, filter);
    }

    @Override
    public Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter) throws IOException {
        return show(Mode.SAVE, title, startDir, filter);
    }

    @Override
    public Optional<Path> chooseDirectory(String title, Path startDir) throws IOException {
        return show(Mode.DIRECTORY, title, startDir, null);
    }

    /**
     * Baut das Kommando für einen Öffnen-Dialog; sichtbar, damit der Filter ohne Anzeige prüfbar ist.
     *
     * @param title    Titel
     * @param startDir Startordner oder {@code null}
     * @param filter   Filter oder {@code null}
     * @return Kommando mit Argumenten
     * @throws IOException wenn kein Dialogwerkzeug verfügbar ist
     */
    public List<String> openCommand(String title, Path startDir, FileDialogFilter filter) throws IOException {
        return command(Mode.OPEN, title, startDir, filter);
    }

    private Optional<Path> show(Mode mode, String title, Path startDir, FileDialogFilter filter)
            throws IOException {
        ProcessResult result = runner.run(command(mode, title, startDir, filter));
        String out = result.stdout().strip();
        if (result.exitCode() == 0 && !out.isEmpty()) {
            return Optional.of(Path.of(out.lines().findFirst().orElseThrow().strip()));
        }
        if (result.exitCode() == 0 || result.exitCode() == 1) {
            return Optional.empty();
        }
        throw new IOException("Dateidialog endete mit Exit-Code " + result.exitCode());
    }

    private List<String> command(Mode mode, String title, Path startDir, FileDialogFilter filter)
            throws IOException {
        return switch (os) {
            case MACOS -> macCommand(mode, title, startDir, filter);
            case WINDOWS -> windowsCommand(mode, title, startDir, filter);
            case LINUX -> linuxCommand(mode, title, startDir, filter);
        };
    }

    private static List<String> macCommand(Mode mode, String title, Path startDir, FileDialogFilter filter) {
        StringBuilder script = new StringBuilder("POSIX path of (");
        script.append(switch (mode) {
            case OPEN -> "choose file";
            case SAVE -> "choose file name";
            case DIRECTORY -> "choose folder";
        });
        script.append(" with prompt ").append(appleString(title));
        if (startDir != null) {
            script.append(" default location POSIX file ").append(appleString(startDir.toString()));
        }
        if (filter != null && mode == Mode.OPEN) {
            script.append(" of type {");
            script.append(String.join(", ",
                    filter.extensions().stream().map(NativeFileDialog::appleString).toList()));
            script.append('}');
        }
        script.append(')');
        return List.of("osascript", "-e", script.toString());
    }

    private static List<String> windowsCommand(Mode mode, String title, Path startDir, FileDialogFilter filter) {
        String type = switch (mode) {
            case OPEN -> "OpenFileDialog";
            case SAVE -> "SaveFileDialog";
            case DIRECTORY -> "FolderBrowserDialog";
        };
        StringBuilder ps = new StringBuilder("Add-Type -AssemblyName System.Windows.Forms; ");
        ps.append("$d = New-Object System.Windows.Forms.").append(type).append("; ");
        if (mode == Mode.DIRECTORY) {
            ps.append("$d.Description = ").append(psString(title)).append("; ");
            if (startDir != null) {
                ps.append("$d.SelectedPath = ").append(psString(startDir.toString())).append("; ");
            }
            ps.append("if ($d.ShowDialog() -eq 'OK') { [Console]::Out.Write($d.SelectedPath) }");
        } else {
            ps.append("$d.Title = ").append(psString(title)).append("; ");
            if (startDir != null) {
                ps.append("$d.InitialDirectory = ").append(psString(startDir.toString())).append("; ");
            }
            if (filter != null) {
                ps.append("$d.Filter = ").append(psString(windowsFilter(filter))).append("; ");
            }
            ps.append("if ($d.ShowDialog() -eq 'OK') { [Console]::Out.Write($d.FileName) }");
        }
        return List.of("powershell", "-NoProfile", "-STA", "-Command", ps.toString());
    }

    private List<String> linuxCommand(Mode mode, String title, Path startDir, FileDialogFilter filter)
            throws IOException {
        List<String> cmd = new ArrayList<>();
        if (toolAvailable.test("zenity")) {
            cmd.add("zenity");
            cmd.add("--file-selection");
            cmd.add("--title=" + title);
            if (mode == Mode.SAVE) {
                cmd.add("--save");
            } else if (mode == Mode.DIRECTORY) {
                cmd.add("--directory");
            }
            if (startDir != null) {
                cmd.add("--filename=" + startDir + "/");
            }
            if (filter != null && mode != Mode.DIRECTORY) {
                cmd.add("--file-filter=" + filter.description() + " | " + String.join(" ", filter.patterns()));
            }
            return cmd;
        }
        if (toolAvailable.test("kdialog")) {
            cmd.add("kdialog");
            cmd.add("--title");
            cmd.add(title);
            cmd.add(switch (mode) {
                case OPEN -> "--getopenfilename";
                case SAVE -> "--getsavefilename";
                case DIRECTORY -> "--getexistingdirectory";
            });
            cmd.add(startDir != null ? startDir.toString() : ".");
            if (filter != null && mode != Mode.DIRECTORY) {
                cmd.add(String.join(" ", filter.patterns()) + "|" + filter.description());
            }
            return cmd;
        }
        throw new IOException("Weder zenity noch kdialog gefunden: kein nativer Dateidialog verfügbar");
    }

    private static String windowsFilter(FileDialogFilter filter) {
        String globs = String.join(";", filter.patterns());
        return filter.description() + " (" + globs + ")|" + globs;
    }

    private static String appleString(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static String psString(String text) {
        return "'" + text.replace("'", "''") + "'";
    }

    private static ProcessResult runProcess(List<String> command) throws IOException {
        Process p = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new ProcessResult(p.waitFor(), out);
        } catch (InterruptedException e) {
            p.destroy();
            Thread.currentThread().interrupt();
            throw new IOException("Dateidialog unterbrochen", e);
        }
    }

    private static boolean onPath(String tool) {
        String path = System.getenv("PATH");
        if (path == null) {
            return false;
        }
        for (String dir : path.split(java.io.File.pathSeparator)) {
            if (!dir.isEmpty() && Files.isExecutable(Path.of(dir, tool))) {
                return true;
            }
        }
        return false;
    }
}
