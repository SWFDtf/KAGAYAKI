package de.swfdtf.net;

import de.swfdtf.core.LocalWebSocketServer;
import de.swfdtf.ui.UiEvent;
import de.swfdtf.ui.WasmRemoteUiCompanion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Desktop-Seite der Browser-Dienste ({@code #5079}, {@code #5080}, {@code #2015}) ohne Browser. */
@Timeout(30)
class WebClientServicesTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static final class Inbox implements WebSocket.Listener {
        final BlockingQueue<String> texts = new LinkedBlockingQueue<>();
        final BlockingQueue<byte[]> binaries = new LinkedBlockingQueue<>();
        private final StringBuilder text = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
                texts.add(text.toString());
                text.setLength(0);
            }
            socket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket socket, ByteBuffer data, boolean last) {
            byte[] bytes = new byte[data.remaining()];
            data.get(bytes);
            binaries.add(bytes);
            socket.request(1);
            return null;
        }

        String next() throws InterruptedException {
            String message = texts.poll(5, TimeUnit.SECONDS);
            assertNotNull(message);
            return message;
        }
    }

    private static WebSocket open(int port, Inbox inbox) {
        return CLIENT.newWebSocketBuilder().buildAsync(URI.create("ws://127.0.0.1:" + port + "/"), inbox).join();
    }

    @Test
    void transportCarriesDatagramsBothWays() throws Exception {
        try (WebSocketTransport.Host host = new WebSocketTransport.Host(0)) {
            Inbox inbox = new Inbox();
            WebSocket client = open(host.port(), inbox);
            WebSocketTransport link = host.accept(5_000);
            assertNotNull(link);
            byte[] large = new byte[70_000];
            large[69_999] = 7;
            link.send(large, large.length, 0);
            link.send(new byte[] {1, 2, 3}, 2, 0);
            assertArrayEquals(large, concat(inbox, large.length));
            assertArrayEquals(new byte[] {1, 2}, inbox.binaries.poll(5, TimeUnit.SECONDS));
            client.sendBinary(ByteBuffer.wrap(new byte[] {9, 8}), true).join();
            byte[] buffer = new byte[16];
            int length;
            while ((length = link.receive(buffer, 0)) < 0) {
                Thread.sleep(5);
            }
            assertEquals(2, length);
            assertEquals(9, buffer[0]);
            link.close();
        }
    }

    // Der JDK-Client liefert große Nachrichten in Teilstücken.
    private static byte[] concat(Inbox inbox, int length) throws InterruptedException {
        ByteBuffer all = ByteBuffer.allocate(length);
        while (all.hasRemaining()) {
            byte[] part = inbox.binaries.poll(5, TimeUnit.SECONDS);
            assertNotNull(part);
            all.put(part);
        }
        return all.array();
    }

    @Test
    void signalingForwardsBetweenRoomMembers() throws Exception {
        try (WebRtcSignalingServer server = new WebRtcSignalingServer(0)) {
            Inbox a = new Inbox();
            Inbox b = new Inbox();
            Inbox c = new Inbox();
            WebSocket host = open(server.port(), a);
            host.sendText("join r", true).join();
            assertEquals("joined host", a.next());
            WebSocket guest = open(server.port(), b);
            guest.sendText("join r", true).join();
            assertEquals("joined guest", b.next());
            assertEquals("peer", a.next());
            guest.sendText("signal {x}", true).join();
            assertEquals("signal {x}", a.next());
            open(server.port(), c).sendText("join r", true).join();
            assertEquals("error ROOM_FULL", c.next());
        }
    }

    @Test
    void companionDeliversEventsOnPumpAndRejectsWrongToken() throws Exception {
        LocalWebSocketServer.Resource page = new LocalWebSocketServer.Resource("text/plain",
                "seite".getBytes(StandardCharsets.UTF_8));
        try (WasmRemoteUiCompanion companion = new WasmRemoteUiCompanion(InetAddress.getLoopbackAddress(), 0,
                path -> path.equals("/") ? page : null)) {
            companion.publish(new WasmRemoteUiCompanion.Snapshot(List.of("Apfel"),
                    List.of(new WasmRemoteUiCompanion.Location("w", "Wald", false)), List.of("a\nb")));
            HttpResponse<String> response = CLIENT.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + companion.port() + "/")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("seite", response.body());
            Inbox intruder = new Inbox();
            open(companion.port(), intruder).sendText("auth falsch", true).join();
            Inbox inbox = new Inbox();
            WebSocket device = open(companion.port(), inbox);
            device.sendText("auth " + companion.token(), true).join();
            assertEquals("state\nI\tApfel\nM\tw\tWald\t0\nL\ta b", inbox.next());
            device.sendText("event 1 use_item Apfel", true).join();
            List<UiEvent> events = new ArrayList<>();
            while (events.isEmpty()) {
                companion.pump(events::add);
                Thread.sleep(2);
            }
            assertEquals(new UiEvent("use_item", "Apfel"), events.get(0));
            assertEquals("ack 1", inbox.next());
            assertEquals(1, companion.devices());
            assertEquals(0, intruder.texts.size());
        }
    }
}
