package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Wayland-/X11-Auswahl ({@code #5431}) gegen einen Fake-Compositor, der das echte Wire-Protokoll
 * spricht (Weston und Xvfb selbst stehen lokal nicht zur Verfügung).
 */
class GlfwPlatformSelectorTest {

    private static final List<String> FULL = List.of("wl_compositor", "wl_shm", "wl_seat", "wl_output",
            "xdg_wm_base", "zxdg_decoration_manager_v1");

    /** Minimaler Compositor: beantwortet get_registry/sync mit den übergebenen Globals. */
    private static final class FakeCompositor implements AutoCloseable {
        final Path socket;
        final ServerSocketChannel server;
        final Thread thread;

        FakeCompositor(Path dir, List<String> globals) throws IOException {
            socket = dir.resolve("wayland-test");
            server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
            server.bind(UnixDomainSocketAddress.of(socket));
            thread = new Thread(() -> serve(globals), "fake-wayland");
            thread.setDaemon(true);
            thread.start();
        }

        private void serve(List<String> globals) {
            while (server.isOpen()) {
                try (SocketChannel client = server.accept()) {
                    ByteBuffer in = ByteBuffer.allocate(24);
                    while (in.hasRemaining()) {
                        if (client.read(in) < 0) {
                            break;
                        }
                    }
                    ByteBuffer out = ByteBuffer.allocate(4096).order(ByteOrder.nativeOrder());
                    int name = 1;
                    for (String global : globals) {
                        byte[] text = (global + "\0").getBytes(StandardCharsets.UTF_8);
                        int padded = (text.length + 3) & ~3;
                        out.putInt(2).putInt(((8 + 4 + 4 + padded + 4) << 16)).putInt(name++).putInt(text.length);
                        out.put(text).put(new byte[padded - text.length]).putInt(1);
                    }
                    out.putInt(3).putInt(12 << 16).putInt(0);
                    out.flip();
                    while (out.hasRemaining()) {
                        client.write(out);
                    }
                } catch (IOException e) {
                    return;
                }
            }
        }

        @Override
        public void close() throws IOException {
            server.close();
        }
    }

    private static Map<String, String> waylandEnv(Path dir, String display) {
        Map<String, String> env = new HashMap<>();
        env.put("XDG_RUNTIME_DIR", dir.toString());
        env.put("WAYLAND_DISPLAY", "wayland-test");
        env.put("XDG_SESSION_TYPE", "wayland");
        if (display != null) {
            env.put("DISPLAY", display);
        }
        return env;
    }

    private final List<String> log = new CopyOnWriteArrayList<>();

    private GlfwPlatformSelector selector() {
        return new GlfwPlatformSelector(new WaylandRegistryProbe(), log::add);
    }

    @Test
    void registryProbeReadsGlobalsFromWireProtocol() throws Exception {
        Path dir = Files.createTempDirectory("wl");
        try (FakeCompositor weston = new FakeCompositor(dir, FULL)) {
            assertEquals(Set.copyOf(FULL), new WaylandRegistryProbe().globals(weston.socket));
        } finally {
            Files.deleteIfExists(dir.resolve("wayland-test"));
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void westonPathStartsNativeWaylandAndLogsBackendClearly() throws Exception {
        Path dir = Files.createTempDirectory("wl");
        try (FakeCompositor weston = new FakeCompositor(dir, FULL)) {
            GlfwPlatformSelector.Selection s = selector().select("Linux", waylandEnv(dir, ":0"));
            assertEquals(GlfwPlatformSelector.Backend.WAYLAND, s.backend());
            assertFalse(s.fellBack());
            assertEquals("Fenster-Backend: Wayland (nativ)", log.get(0));
            List<int[]> hints = new ArrayList<>();
            s.applyTo((hint, value) -> hints.add(new int[]{hint, value}));
            assertEquals(0x00050003, hints.get(0)[0]);
            assertEquals(0x00060003, hints.get(0)[1]);
        } finally {
            Files.deleteIfExists(dir.resolve("wayland-test"));
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void missingCompositorProtocolFallsBackToXWayland() throws Exception {
        Path dir = Files.createTempDirectory("wl");
        List<String> noShell = new ArrayList<>(FULL);
        noShell.remove("xdg_wm_base");
        try (FakeCompositor limited = new FakeCompositor(dir, noShell)) {
            GlfwPlatformSelector.Selection s = selector().select("Linux", waylandEnv(dir, ":0"));
            assertEquals(GlfwPlatformSelector.Backend.XWAYLAND, s.backend());
            assertEquals(List.of("xdg_wm_base"), s.missingProtocols());
            assertEquals(0x00060004, s.backend().glfwPlatform());
            assertTrue(log.get(0).startsWith("Fenster-Backend: X11 über XWayland — Rückfall:"), log.get(0));
            assertTrue(log.get(0).contains("xdg_wm_base"));
        } finally {
            Files.deleteIfExists(dir.resolve("wayland-test"));
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void unreachableWaylandSocketFallsBackToXWayland() throws Exception {
        Path dir = Files.createTempDirectory("wl");
        try {
            GlfwPlatformSelector.Selection s = selector().select("Linux", waylandEnv(dir, ":0"));
            assertEquals(GlfwPlatformSelector.Backend.XWAYLAND, s.backend());
            assertTrue(s.fallbackReason().contains("nicht vorhanden"));
        } finally {
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void xvfbPathUsesNativeX11() {
        GlfwPlatformSelector.Selection s = selector().select("Linux", Map.of("DISPLAY", ":99"));
        assertEquals(GlfwPlatformSelector.Backend.X11, s.backend());
        assertEquals("Fenster-Backend: X11 (nativ)", log.get(0));
        assertFalse(s.fellBack());
    }

    @Test
    void noDisplayAtAllAndOtherOperatingSystems() {
        GlfwPlatformSelector.Selection none = selector().select("Linux", Map.of());
        assertEquals(GlfwPlatformSelector.Backend.NONE, none.backend());
        assertEquals(GlfwPlatformSelector.Backend.COCOA, selector().select("Mac OS X", Map.of()).backend());
        assertEquals(GlfwPlatformSelector.Backend.WIN32, selector().select("Windows 11", Map.of()).backend());
    }

    @Test
    void configureForCurrentProcessChoosesBackendOfHostOperatingSystem() {
        GlfwPlatformSelector.Selection s = GlfwPlatformSelector.configureForCurrentProcess();
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (os.contains("mac")) {
            assertEquals(GlfwPlatformSelector.Backend.COCOA, s.backend());
        } else if (os.contains("win")) {
            assertEquals(GlfwPlatformSelector.Backend.WIN32, s.backend());
        }
        assertTrue(s.logLine().startsWith("Fenster-Backend: "));
    }

    @Test
    void probeFailsOnClosedConnection() throws Exception {
        Path dir = Files.createTempDirectory("wl");
        Path socket = dir.resolve("wayland-test");
        try (ServerSocketChannel server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)) {
            server.bind(UnixDomainSocketAddress.of(socket));
            Thread closer = new Thread(() -> {
                try (SocketChannel c = server.accept()) {
                    c.read(ByteBuffer.allocate(24));
                } catch (IOException ignored) {
                    // Test-Server beendet
                }
            });
            closer.setDaemon(true);
            closer.start();
            assertThrows(IOException.class, () -> new WaylandRegistryProbe().globals(socket));
        } finally {
            Files.deleteIfExists(socket);
            Files.deleteIfExists(dir);
        }
    }
}
