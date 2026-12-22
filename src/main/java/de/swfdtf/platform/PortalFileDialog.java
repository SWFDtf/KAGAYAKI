package de.swfdtf.platform;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Dateidialoge über das XDG-Desktop-Portal ({@code org.freedesktop.portal.FileChooser}) per D-Bus ({@code #5453}).
 *
 * <p>Unter Flatpak und Snap darf die Anwendung das Dateisystem nicht direkt durchsuchen. Der Portal-Dienst zeigt
 * den Dialog außerhalb der Sandbox und stellt die gewählte Datei über das Dokumentenportal bereit
 * ({@code file:///run/user/…/doc/…}); die Anwendung erhält nur, was der Nutzer auswählt. Der D-Bus-Zugriff ist
 * reines Java ({@link DBusClient}), sodass keine native Bibliothek nötig ist.</p>
 */
public final class PortalFileDialog implements FileDialog {

    private static final String PORTAL = "org.freedesktop.portal.Desktop";
    private static final String PORTAL_PATH = "/org/freedesktop/portal/desktop";
    private static final String FILE_CHOOSER = "org.freedesktop.portal.FileChooser";
    private static final String REQUEST_PREFIX = "/org/freedesktop/portal/desktop/request/";
    private static final long CALL_TIMEOUT_MS = 15_000L;
    private static final AtomicInteger TOKENS = new AtomicInteger();

    private final Supplier<String> busAddress;
    private final long responseTimeoutMs;

    /**
     * Erzeugt einen Dialog für den Sitzungsbus des Prozesses ({@code DBUS_SESSION_BUS_ADDRESS}).
     */
    public PortalFileDialog() {
        this(PortalFileDialog::sessionBusAddress, 10L * 60L * 1000L);
    }

    /**
     * Erzeugt einen Dialog mit eigener Busadresse.
     *
     * @param busAddress        liefert die Busadresse, z. B. {@code unix:path=/run/user/1000/bus}
     * @param responseTimeoutMs Zeitgrenze für die Antwort des Nutzers in Millisekunden
     */
    public PortalFileDialog(Supplier<String> busAddress, long responseTimeoutMs) {
        this.busAddress = busAddress;
        this.responseTimeoutMs = responseTimeoutMs;
    }

    /**
     * Liefert die Adresse des Sitzungsbusses.
     *
     * @return Wert von {@code DBUS_SESSION_BUS_ADDRESS} oder der Standardpfad unter {@code XDG_RUNTIME_DIR}
     */
    public static String sessionBusAddress() {
        String env = System.getenv("DBUS_SESSION_BUS_ADDRESS");
        if (env != null && !env.isBlank()) {
            return env;
        }
        String runtime = System.getenv("XDG_RUNTIME_DIR");
        return "unix:path=" + (runtime != null && !runtime.isBlank() ? runtime : "/run/user/1000") + "/bus";
    }

    @Override
    public Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter) throws IOException {
        return request("OpenFile", title, startDir, filter, false);
    }

    @Override
    public Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter) throws IOException {
        return request("SaveFile", title, startDir, filter, false);
    }

    @Override
    public Optional<Path> chooseDirectory(String title, Path startDir) throws IOException {
        return request("OpenFile", title, startDir, null, true);
    }

    private Optional<Path> request(String method, String title, Path startDir, FileDialogFilter filter,
                                   boolean directory) throws IOException {
        try (DBusClient bus = DBusClient.connect(busAddress.get())) {
            String token = "kagayaki" + TOKENS.incrementAndGet();
            String expected = REQUEST_PREFIX + bus.uniqueName().substring(1).replace('.', '_') + "/" + token;
            addMatch(bus, expected);
            Map<Object, Object> options = new LinkedHashMap<>();
            options.put("handle_token", new DBusCodec.Variant("s", token));
            if (directory) {
                options.put("directory", new DBusCodec.Variant("b", Boolean.TRUE));
            }
            if (filter != null) {
                options.put("filters", new DBusCodec.Variant("a(sa(us))", List.of(filterEntry(filter))));
            }
            if (startDir != null) {
                byte[] dir = (startDir + "\0").getBytes(StandardCharsets.UTF_8);
                options.put("current_folder", new DBusCodec.Variant("ay", dir));
            }
            DBusCodec.Message reply = bus.call(PORTAL, PORTAL_PATH, FILE_CHOOSER, method, "ssa{sv}",
                    List.of("", title, options), CALL_TIMEOUT_MS);
            String handle = (String) reply.body().get(0);
            if (!handle.equals(expected)) {
                addMatch(bus, handle);
            }
            DBusCodec.Message response = bus.awaitSignal(handle, "Response", responseTimeoutMs);
            return parse(response);
        } catch (TimeoutException e) {
            throw new IOException("Keine Antwort des Datei-Portals", e);
        }
    }

    private static void addMatch(DBusClient bus, String requestPath) throws IOException {
        String rule = "type='signal',interface='org.freedesktop.portal.Request',member='Response',path='"
                + requestPath + "'";
        bus.call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "AddMatch", "s",
                List.of(rule), CALL_TIMEOUT_MS);
    }

    private static List<Object> filterEntry(FileDialogFilter filter) {
        List<Object> globs = new ArrayList<>();
        for (String pattern : filter.patterns()) {
            globs.add(List.of(0, pattern));
        }
        return List.of(filter.description(), globs);
    }

    /**
     * Liest die Antwort des Portals.
     *
     * @param signal Signal {@code Response(u, a{sv})}
     * @return gewählter Pfad oder leer bei Abbruch
     * @throws IOException wenn das Portal einen Fehler meldet oder die Antwort unvollständig ist
     */
    @SuppressWarnings("unchecked")
    static Optional<Path> parse(DBusCodec.Message signal) throws IOException {
        int code = ((Number) signal.body().get(0)).intValue();
        if (code == 1) {
            return Optional.empty();
        }
        if (code != 0) {
            throw new IOException("Datei-Portal meldet Fehlercode " + code);
        }
        Map<Object, Object> results = (Map<Object, Object>) signal.body().get(1);
        Object uris = results.get("uris") instanceof DBusCodec.Variant v ? v.value() : null;
        if (!(uris instanceof List<?> list) || list.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Path.of(URI.create((String) list.get(0))));
    }
}
