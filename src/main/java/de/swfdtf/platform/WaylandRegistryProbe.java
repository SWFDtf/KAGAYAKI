package de.swfdtf.platform;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Fragt einen Wayland-Compositor in reinem Java nach seinen globalen Protokollen ({@code #5431}).
 *
 * <p>Verbindet sich mit dem Unix-Domain-Socket, sendet {@code wl_display.get_registry} und
 * {@code wl_display.sync} und liest die {@code wl_registry.global}-Ereignisse bis zum {@code wl_callback.done}.
 * Das Wire-Format ist Wayland-Standard: Header aus Objekt-ID und {@code (Größe << 16) | Opcode} in nativer
 * Byte-Reihenfolge, Strings mit Länge inklusive NUL und auf 4 Byte aufgefüllt. Zustandslos, thread-sicher.</p>
 */
public final class WaylandRegistryProbe implements GlfwPlatformSelector.WaylandProbe {

    private static final int DISPLAY_ID = 1;
    private static final int REGISTRY_ID = 2;
    private static final int CALLBACK_ID = 3;
    private static final int HEADER_BYTES = 8;
    private static final long TIMEOUT_NANOS = 2_000_000_000L;

    /** Erzeugt die Abfrage. */
    public WaylandRegistryProbe() {
    }

    @Override
    public Set<String> globals(Path socket) throws IOException {
        try (SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
            channel.connect(UnixDomainSocketAddress.of(socket));
            ByteBuffer request = ByteBuffer.allocate(24).order(ByteOrder.nativeOrder());
            request.putInt(DISPLAY_ID).putInt((12 << 16) | 1).putInt(REGISTRY_ID);
            request.putInt(DISPLAY_ID).putInt((12 << 16)).putInt(CALLBACK_ID);
            request.flip();
            while (request.hasRemaining()) {
                channel.write(request);
            }
            channel.configureBlocking(false);
            Set<String> globals = new LinkedHashSet<>();
            long deadline = System.nanoTime() + TIMEOUT_NANOS;
            ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.nativeOrder());
            while (true) {
                readFully(channel, header, deadline);
                int object = header.getInt(0);
                int sizeAndOpcode = header.getInt(4);
                int size = sizeAndOpcode >>> 16;
                int opcode = sizeAndOpcode & 0xFFFF;
                if (size < HEADER_BYTES) {
                    throw new IOException("Ungültige Wayland-Nachricht (Größe " + size + ")");
                }
                ByteBuffer body = ByteBuffer.allocate(size - HEADER_BYTES).order(ByteOrder.nativeOrder());
                readFully(channel, body, deadline);
                if (object == REGISTRY_ID && opcode == 0) {
                    int length = body.getInt(4);
                    globals.add(new String(body.array(), 8, Math.max(0, length - 1), StandardCharsets.UTF_8));
                } else if (object == CALLBACK_ID && opcode == 0) {
                    return globals;
                } else if (object == DISPLAY_ID && opcode == 0) {
                    throw new IOException("Wayland-Protokollfehler (wl_display.error)");
                }
            }
        }
    }

    private static void readFully(SocketChannel channel, ByteBuffer buffer, long deadline) throws IOException {
        buffer.clear();
        while (buffer.hasRemaining()) {
            int read = channel.read(buffer);
            if (read < 0) {
                throw new IOException("Compositor hat die Verbindung geschlossen");
            }
            if (read == 0) {
                if (System.nanoTime() > deadline) {
                    throw new IOException("Zeitüberschreitung bei der Wayland-Registry-Abfrage");
                }
                Thread.onSpinWait();
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Unterbrochen", e);
                }
            }
        }
        buffer.flip();
    }
}
