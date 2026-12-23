package de.swfdtf.platform;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft den D-Bus-Codec und das Datei-Portal ({@code #5453}). Der Portal-Dienst läuft hier als zweiter Client an
 * einem echten {@code dbus-daemon}; es ist keine Flatpak-Sandbox beteiligt.
 */
@Timeout(60)
class PortalFileDialogTest {

    private Process daemon;
    private String address;
    private Path dir;
    private Thread service;
    private final AtomicReference<Map<Object, Object>> lastOptions = new AtomicReference<>();
    private final AtomicReference<String> lastMethod = new AtomicReference<>();
    private volatile int responseCode;
    private volatile String responseUri;

    @BeforeEach
    void startDaemon() throws Exception {
        Path bin = findDaemon();
        assumeTrue(bin != null, "dbus-daemon nicht installiert");
        dir = Files.createTempDirectory("kgy");
        Path socket = dir.resolve("bus");
        assumeTrue(socket.toString().length() < 90, "Socketpfad zu lang");
        Path conf = dir.resolve("bus.conf");
        Files.writeString(conf, "<busconfig><type>session</type><listen>unix:path=" + socket + "</listen>"
                + "<auth>EXTERNAL</auth><policy context=\"default\"><allow send_destination=\"*\" "
                + "eavesdrop=\"true\"/><allow eavesdrop=\"true\"/><allow own=\"*\"/></policy></busconfig>");
        daemon = new ProcessBuilder(bin.toString(), "--nofork", "--config-file=" + conf, "--print-address")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        address = new BufferedReader(new InputStreamReader(daemon.getInputStream(), StandardCharsets.UTF_8))
                .readLine();
        assumeTrue(address != null && address.startsWith("unix:"), "dbus-daemon startet nicht");
    }

    @AfterEach
    void stopDaemon() throws IOException, InterruptedException {
        if (service != null) {
            service.interrupt();
        }
        if (daemon != null) {
            daemon.destroy();
            // Der Daemon entfernt seinen Socket beim Beenden selbst; erst danach aufräumen.
            daemon.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
        }
        if (dir != null) {
            try (var files = Files.walk(dir)) {
                files.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
    }

    private static Path findDaemon() {
        String path = System.getenv("PATH") + java.io.File.pathSeparator + "/opt/homebrew/bin:/usr/local/bin:/usr/bin";
        for (String d : path.split(java.io.File.pathSeparator)) {
            Path p = Path.of(d, "dbus-daemon");
            if (Files.isExecutable(p)) {
                return p;
            }
        }
        return null;
    }

    /** Startet den simulierten Portal-Dienst; er beantwortet einen Aufruf und sendet {@code Response}. */
    private void startPortal() throws Exception {
        DBusClient portal = DBusClient.connect(address);
        DBusCodec.Message owner = portal.call("org.freedesktop.DBus", "/org/freedesktop/DBus",
                "org.freedesktop.DBus", "RequestName", "su", List.of("org.freedesktop.portal.Desktop", 0), 5000);
        assertEquals(1, ((Number) owner.body().get(0)).intValue(), "Name erhalten");
        service = new Thread(() -> {
            try (portal) {
                while (!Thread.currentThread().isInterrupted()) {
                    DBusCodec.Message m = portal.receive(30_000);
                    if (m.type() != DBusCodec.METHOD_CALL
                            || !"org.freedesktop.portal.FileChooser".equals(m.text(DBusCodec.FIELD_INTERFACE))) {
                        continue;
                    }
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> options = (Map<Object, Object>) m.body().get(2);
                    lastOptions.set(options);
                    lastMethod.set(m.text(DBusCodec.FIELD_MEMBER));
                    String sender = m.text(DBusCodec.FIELD_SENDER);
                    String token = (String) ((DBusCodec.Variant) options.get("handle_token")).value();
                    String handle = "/org/freedesktop/portal/desktop/request/"
                            + sender.substring(1).replace('.', '_') + "/" + token;
                    Map<Integer, Object> rf = new LinkedHashMap<>();
                    rf.put(DBusCodec.FIELD_REPLY_SERIAL, m.serial());
                    rf.put(DBusCodec.FIELD_DESTINATION, sender);
                    rf.put(DBusCodec.FIELD_SIGNATURE, "o");
                    portal.write(new DBusCodec.Message(DBusCodec.METHOD_RETURN, 1, rf, "o", List.of(handle)));
                    Map<Object, Object> results = new LinkedHashMap<>();
                    if (responseUri != null) {
                        results.put("uris", new DBusCodec.Variant("as", List.of(responseUri)));
                    }
                    Map<Integer, Object> sf = new LinkedHashMap<>();
                    sf.put(DBusCodec.FIELD_PATH, handle);
                    sf.put(DBusCodec.FIELD_INTERFACE, "org.freedesktop.portal.Request");
                    sf.put(DBusCodec.FIELD_MEMBER, "Response");
                    sf.put(DBusCodec.FIELD_DESTINATION, sender);
                    sf.put(DBusCodec.FIELD_SIGNATURE, "ua{sv}");
                    portal.write(new DBusCodec.Message(DBusCodec.SIGNAL, 2, sf, "ua{sv}",
                            List.of(responseCode, results)));
                }
            } catch (IOException e) {
                // Test beendet: Verbindung geschlossen
            }
        });
        service.setDaemon(true);
        service.start();
    }

    @Test
    void helloMessageUsesTheSpecifiedWireLayout() {
        Map<Integer, Object> f = new LinkedHashMap<>();
        f.put(DBusCodec.FIELD_PATH, "/org/freedesktop/DBus");
        f.put(DBusCodec.FIELD_DESTINATION, "org.freedesktop.DBus");
        f.put(DBusCodec.FIELD_INTERFACE, "org.freedesktop.DBus");
        f.put(DBusCodec.FIELD_MEMBER, "Hello");
        byte[] wire = DBusCodec.encode(new DBusCodec.Message(DBusCodec.METHOD_CALL, 1, f, "", List.of()));
        // Aus der D-Bus-Spezifikation: Kopffelder 110 Bytes, Kopf auf 8 aufgefüllt = 128 Bytes.
        assertEquals('l', wire[0]);
        assertEquals(1, wire[1]);
        assertEquals(1, wire[3]);
        assertEquals(110, wire[12]);
        assertEquals(128, wire.length);
    }

    @Test
    void codecRoundTripsNestedVariantsAndByteArrays() throws Exception {
        Map<Object, Object> dict = new LinkedHashMap<>();
        dict.put("filters", new DBusCodec.Variant("a(sa(us))",
                List.of(List.of("vJava", List.of(List.of(0, "*.vjava"))))));
        dict.put("current_folder", new DBusCodec.Variant("ay", "/tmp\0".getBytes(StandardCharsets.UTF_8)));
        dict.put("multiple", new DBusCodec.Variant("b", Boolean.TRUE));
        Map<Integer, Object> f = new LinkedHashMap<>();
        f.put(DBusCodec.FIELD_PATH, "/x");
        f.put(DBusCodec.FIELD_MEMBER, "M");
        f.put(DBusCodec.FIELD_SIGNATURE, "ssa{sv}");
        byte[] wire = DBusCodec.encode(new DBusCodec.Message(DBusCodec.METHOD_CALL, 7, f, "ssa{sv}",
                List.of("", "Titel äö", dict)));
        DBusCodec.Message back = DBusCodec.decode(new java.io.ByteArrayInputStream(wire));
        assertEquals(7, back.serial());
        assertEquals("Titel äö", back.body().get(1));
        @SuppressWarnings("unchecked")
        Map<Object, Object> d = (Map<Object, Object>) back.body().get(2);
        assertEquals(dict.keySet(), d.keySet());
        assertEquals(List.of(List.of("vJava", List.of(List.of(0, "*.vjava")))),
                ((DBusCodec.Variant) d.get("filters")).value());
        assertEquals(Boolean.TRUE, ((DBusCodec.Variant) d.get("multiple")).value());
    }

    @Test
    void userPicksScreenshotFolderOutsideTheSandboxThroughThePortal() throws Exception {
        startPortal();
        responseCode = 0;
        responseUri = "file:///run/user/1000/doc/3f2a/Screenshots";
        PortalFileDialog dialog = new PortalFileDialog(() -> address, 20_000);
        Optional<Path> chosen = dialog.chooseDirectory("Screenshot-Ordner", Path.of("/home/x"));
        assertEquals(Optional.of(Path.of("/run/user/1000/doc/3f2a/Screenshots")), chosen);
        assertEquals("OpenFile", lastMethod.get());
        assertEquals(Boolean.TRUE, ((DBusCodec.Variant) lastOptions.get().get("directory")).value());
    }

    @Test
    void openFileSendsTheVJavaFilterAndCancelIsEmpty() throws Exception {
        startPortal();
        responseCode = 1;
        responseUri = null;
        PortalFileDialog dialog = new PortalFileDialog(() -> address, 20_000);
        assertEquals(Optional.empty(), dialog.openFile("Import", null, FileDialogFilter.VJAVA));
        assertEquals(List.of(List.of("vJava-Skripte", List.of(List.of(0, "*.vjava")))),
                ((DBusCodec.Variant) lastOptions.get().get("filters")).value());
    }

    @Test
    void missingPortalServiceReportsAnError() {
        PortalFileDialog dialog = new PortalFileDialog(() -> address, 2_000);
        IOException e = assertThrows(IOException.class, () -> dialog.openFile("x", null, null));
        assertTrue(e.getMessage().contains("ServiceUnknown") || e.getMessage().contains("NameHasNoOwner"),
                e.getMessage());
    }

    @Test
    void sandboxDetectionPrefersFlatpakThenSnap() {
        assertEquals(FileDialogs.Sandbox.FLATPAK,
                FileDialogs.detectSandbox(Map.of(), p -> p.toString().equals("/.flatpak-info")));
        assertEquals(FileDialogs.Sandbox.FLATPAK, FileDialogs.detectSandbox(Map.of("FLATPAK_ID", "a.b"), p -> false));
        assertEquals(FileDialogs.Sandbox.SNAP,
                FileDialogs.detectSandbox(Map.of("SNAP", "/snap/x", "SNAP_NAME", "x"), p -> false));
        assertEquals(FileDialogs.Sandbox.NONE, FileDialogs.detectSandbox(Map.of(), p -> false));
        assertTrue(FileDialogs.forSandbox(FileDialogs.Sandbox.FLATPAK) instanceof PortalFileDialog);
        assertTrue(FileDialogs.forSandbox(FileDialogs.Sandbox.NONE) instanceof NativeFileDialog);
    }
}
