package de.swfdtf.platform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Wählt den passenden {@link FileDialog} für die Laufumgebung ({@code #5453}, {@code #5454}).
 *
 * <p>In einer Flatpak- oder Snap-Sandbox ist das XDG-Desktop-Portal der einzige erlaubte Weg zu Dateien
 * außerhalb der Sandbox; sonst kommen die Dialoge des Betriebssystems zum Einsatz.</p>
 */
public final class FileDialogs {

    /** Art der Sandbox des Prozesses. */
    public enum Sandbox {
        /** Keine Sandbox. */
        NONE,
        /** Flatpak. */
        FLATPAK,
        /** Snap. */
        SNAP
    }

    private FileDialogs() {
    }

    /**
     * Erkennt die Sandbox.
     *
     * @param env    Umgebungsvariablen
     * @param exists prüft, ob eine Datei existiert (z. B. {@code /.flatpak-info})
     * @return Sandbox-Art
     */
    public static Sandbox detectSandbox(Map<String, String> env, Predicate<Path> exists) {
        if (exists.test(Path.of("/.flatpak-info")) || notBlank(env.get("FLATPAK_ID"))) {
            return Sandbox.FLATPAK;
        }
        if (notBlank(env.get("SNAP")) && notBlank(env.get("SNAP_NAME"))) {
            return Sandbox.SNAP;
        }
        return Sandbox.NONE;
    }

    /**
     * Liefert den Dialog für eine Umgebung.
     *
     * @param sandbox Sandbox-Art
     * @return Portal-Dialog in Flatpak und Snap, sonst der native Dialog des Systems
     */
    public static FileDialog forSandbox(Sandbox sandbox) {
        return sandbox == Sandbox.NONE ? new NativeFileDialog() : new PortalFileDialog();
    }

    /**
     * Liefert den Dialog für den laufenden Prozess.
     *
     * @return passender Dialog
     */
    public static FileDialog forCurrentProcess() {
        return forSandbox(detectSandbox(System.getenv(), Files::exists));
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
