package de.swfdtf.platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Wählt das GLFW-Fensterbackend: unter Linux bevorzugt natives Wayland, sonst kontrollierter Rückfall auf
 * XWayland bzw. X11 ({@code #5431}).
 *
 * <p>Wayland wird nur gewählt, wenn die Sitzung eines anbietet ({@code WAYLAND_DISPLAY}), der Socket erreichbar
 * ist und der Compositor alle von GLFW benötigten Protokolle ({@link #REQUIRED_PROTOCOLS}) bereitstellt (Abfrage
 * über {@link WaylandProbe}, standardmäßig {@link WaylandRegistryProbe}). Fehlt etwas, wird mit {@code DISPLAY}
 * auf X11 zurückgefallen — in einer Wayland-Sitzung heißt das {@link Backend#XWAYLAND}, sonst
 * {@link Backend#X11}. {@link Selection#logLine()} benennt das Backend eindeutig; {@link
 * Selection#applyTo(BiConsumer)} setzt den Init-Hint {@code GLFW_PLATFORM} vor {@code glfwInit}. Unter macOS
 * und Windows wird {@code COCOA} bzw. {@code WIN32} festgelegt. Zustandslos, thread-sicher.</p>
 */
public final class GlfwPlatformSelector {

    /** GLFW-Init-Hint {@code GLFW_PLATFORM}. */
    public static final int GLFW_PLATFORM_HINT = 0x00050003;
    /** Protokolle, die der GLFW-Wayland-Backend voraussetzt. */
    public static final Set<String> REQUIRED_PROTOCOLS =
            Set.of("wl_compositor", "wl_shm", "wl_seat", "wl_output", "xdg_wm_base");

    /** Gewähltes Backend. */
    public enum Backend {
        /** Natives Wayland. */
        WAYLAND(0x00060003, "Wayland (nativ)"),
        /** X11 über XWayland innerhalb einer Wayland-Sitzung (Rückfall). */
        XWAYLAND(0x00060004, "X11 über XWayland"),
        /** Natives X11 (z. B. unter Xvfb oder einer X11-Sitzung). */
        X11(0x00060004, "X11 (nativ)"),
        /** macOS Cocoa. */
        COCOA(0x00060002, "Cocoa (nativ)"),
        /** Windows Win32. */
        WIN32(0x00060001, "Win32 (nativ)"),
        /** Kein Display erreichbar (headless). */
        NONE(0x00060000, "kein Display (GLFW wählt selbst)");

        private final int glfwPlatform;
        private final String label;

        Backend(int glfwPlatform, String label) {
            this.glfwPlatform = glfwPlatform;
            this.label = label;
        }

        /**
         * Wert des GLFW-Plattform-Hints ({@code GLFW_PLATFORM_*}).
         *
         * @return Konstante
         */
        public int glfwPlatform() {
            return glfwPlatform;
        }

        /**
         * Lesbare Bezeichnung.
         *
         * @return Bezeichnung
         */
        public String label() {
            return label;
        }
    }

    /** Fragt die Protokolle eines Wayland-Compositors ab. */
    @FunctionalInterface
    public interface WaylandProbe {

        /**
         * Liefert die globalen Protokollnamen des Compositors.
         *
         * @param socket Pfad des Wayland-Sockets
         * @return Namen (z. B. {@code xdg_wm_base})
         * @throws IOException wenn der Compositor nicht erreichbar ist
         */
        Set<String> globals(Path socket) throws IOException;
    }

    /**
     * Ergebnis der Auswahl.
     *
     * @param backend          gewähltes Backend
     * @param fallbackReason   Grund des Rückfalls (leer, wenn nicht zurückgefallen wurde)
     * @param missingProtocols fehlende Wayland-Protokolle (leer, wenn alle vorhanden oder nicht geprüft)
     */
    public record Selection(Backend backend, String fallbackReason, List<String> missingProtocols) {

        /**
         * Kopiert die Liste.
         *
         * @param backend          Backend
         * @param fallbackReason   Rückfallgrund
         * @param missingProtocols fehlende Protokolle
         */
        public Selection {
            missingProtocols = List.copyOf(missingProtocols);
        }

        /**
         * Gibt an, ob von Wayland zurückgefallen wurde.
         *
         * @return {@code true} bei Rückfall
         */
        public boolean fellBack() {
            return !fallbackReason.isEmpty();
        }

        /**
         * Eindeutige Logzeile mit dem gewählten Backend.
         *
         * @return Zeile
         */
        public String logLine() {
            String line = "Fenster-Backend: " + backend.label();
            return fellBack() ? line + " — Rückfall: " + fallbackReason : line;
        }

        /**
         * Setzt den Init-Hint vor {@code glfwInit}.
         *
         * @param initHint entspricht {@code GLFW.glfwInitHint(int, int)}
         */
        public void applyTo(BiConsumer<Integer, Integer> initHint) {
            initHint.accept(GLFW_PLATFORM_HINT, backend.glfwPlatform());
        }
    }

    private final WaylandProbe probe;
    private final Consumer<String> log;

    /**
     * Erzeugt den Selektor.
     *
     * @param probe Protokollabfrage
     * @param log   Protokollsenke
     */
    public GlfwPlatformSelector(WaylandProbe probe, Consumer<String> log) {
        this.probe = Objects.requireNonNull(probe, "probe");
        this.log = Objects.requireNonNull(log, "log");
    }

    /**
     * Wählt das Backend für den laufenden Prozess, protokolliert es auf {@code System.err} und setzt unter Linux den
     * GLFW-Init-Hint {@code GLFW_PLATFORM}. Muss vor dem ersten {@code glfwInit} aufgerufen werden.
     *
     * @return gewählte Auswahl
     */
    public static Selection configureForCurrentProcess() {
        String os = System.getProperty("os.name", "");
        Selection selection = new GlfwPlatformSelector(new WaylandRegistryProbe(),
                line -> System.err.println("[Platform] " + line)).select(os, System.getenv());
        if (os.toLowerCase(Locale.ROOT).contains("linux")) {
            try {
                selection.applyTo(org.lwjgl.glfw.GLFW::glfwInitHint);
            } catch (LinkageError e) {
                System.err.println("[Platform] GLFW-Natives nicht ladbar, Plattform-Hint entfällt: " + e.getMessage());
            }
        }
        return selection;
    }

    /**
     * Wählt das Backend und protokolliert die Entscheidung.
     *
     * @param osName {@code os.name}
     * @param env    Umgebungsvariablen ({@code WAYLAND_DISPLAY}, {@code XDG_RUNTIME_DIR}, {@code DISPLAY},
     *               {@code XDG_SESSION_TYPE})
     * @return Auswahl
     */
    public Selection select(String osName, Map<String, String> env) {
        Selection selection = decide(osName.toLowerCase(Locale.ROOT), env);
        log.accept(selection.logLine());
        return selection;
    }

    private Selection decide(String os, Map<String, String> env) {
        if (os.contains("mac") || os.contains("darwin")) {
            return new Selection(Backend.COCOA, "", List.of());
        }
        if (os.contains("win")) {
            return new Selection(Backend.WIN32, "", List.of());
        }
        String wayland = blankToNull(env.get("WAYLAND_DISPLAY"));
        String display = blankToNull(env.get("DISPLAY"));
        boolean waylandSession = wayland != null || "wayland".equalsIgnoreCase(env.get("XDG_SESSION_TYPE"));
        String reason = "";
        List<String> missing = List.of();
        if (wayland != null) {
            Path socket = Path.of(wayland).isAbsolute() ? Path.of(wayland)
                    : Path.of(blankToNull(env.get("XDG_RUNTIME_DIR")) == null ? "/run/user/0"
                            : env.get("XDG_RUNTIME_DIR")).resolve(wayland);
            if (!Files.exists(socket)) {
                reason = "Wayland-Socket " + socket + " nicht vorhanden";
            } else {
                try {
                    Set<String> globals = probe.globals(socket);
                    List<String> absent = new ArrayList<>();
                    for (String required : REQUIRED_PROTOCOLS.stream().sorted().toList()) {
                        if (!globals.contains(required)) {
                            absent.add(required);
                        }
                    }
                    if (absent.isEmpty()) {
                        return new Selection(Backend.WAYLAND, "", List.of());
                    }
                    missing = absent;
                    reason = "Compositor-Protokoll(e) fehlen: " + String.join(", ", absent);
                } catch (IOException e) {
                    reason = "Compositor nicht abfragbar (" + e.getMessage() + ")";
                }
            }
        } else if (waylandSession) {
            reason = "Wayland-Sitzung ohne WAYLAND_DISPLAY";
        }
        if (display != null) {
            return new Selection(waylandSession ? Backend.XWAYLAND : Backend.X11, reason, missing);
        }
        return new Selection(Backend.NONE, reason.isEmpty() ? "weder WAYLAND_DISPLAY noch DISPLAY gesetzt"
                : reason + "; DISPLAY fehlt", missing);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
