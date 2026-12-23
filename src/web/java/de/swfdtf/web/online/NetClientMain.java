package de.swfdtf.web.online;

import de.swfdtf.net.KagTransport;
import de.swfdtf.net.RollbackSession;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;

/**
 * Testseite der Transporte: {@code ?mode=ws&port=…} verbindet sich für {@code #5079} mit dem Desktop (Kanalecho und
 * gemeinsame Rollback-Session), {@code ?mode=rtc&port=…&room=…} für {@code #5080} mit einem zweiten Browser.
 * Ergebnisse stehen als {@code data-*}-Attribute am {@code body}.
 */
public final class NetClientMain {

    private static final int PERIOD_MILLIS = 8;

    private NetClientMain() {
    }

    /**
     * Startet die Seite.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        String url = "ws://127.0.0.1:" + parameter("port") + "/";
        if ("ws".equals(parameter("mode"))) {
            echo(url);
            session("ws://127.0.0.1:" + parameter("sessionPort") + "/");
        } else {
            peer(url, parameter("room"));
        }
    }

    // Jede Nachricht geht auf demselben Kanal zurück.
    private static void echo(String url) {
        KagTransport transport = new KagTransport(new BrowserWebSocketTransport(url));
        Window.setInterval(() -> transport.update(System.currentTimeMillis(), transport::send), PERIOD_MILLIS);
    }

    private static void session(String url) {
        BrowserWebSocketTransport link = new BrowserWebSocketTransport(url);
        RollbackSession session = new RollbackSession(new SessionGame(), new KagTransport(link), 1,
                RollbackSession.Config.defaults());
        StringBuilder hashes = new StringBuilder();
        session.setChecksumListener((tick, hash) -> {
            if (tick % 50 == 0) {
                hashes.append(tick).append(':').append(hash).append(';');
                attribute("data-hashes", hashes.toString());
            }
        });
        Window.setInterval(() -> {
            if (link.isOpen()) {
                session.advanceFrame(SessionGame.input(1, session.currentTick()), System.currentTimeMillis());
            }
        }, PERIOD_MILLIS);
    }

    private static void peer(String url, String room) {
        WebRtcTransport link = new WebRtcTransport(url, room, "");
        KagTransport transport = new KagTransport(link);
        boolean[] greeted = new boolean[1];
        StringBuilder received = new StringBuilder();
        Window.setInterval(() -> {
            attribute("data-error", link.error());
            if (!link.isOpen()) {
                return;
            }
            if (!greeted[0]) {
                greeted[0] = true;
                attribute("data-setup", String.valueOf(link.setupMillis()));
                for (KagTransport.Channel channel : KagTransport.Channel.values()) {
                    transport.send(channel, new byte[] {(byte) channel.ordinal()});
                }
            }
            transport.update(System.currentTimeMillis(), (channel, payload) -> {
                received.append(channel.name()).append(payload[0]).append(';');
                attribute("data-received", received.toString());
            });
        }, PERIOD_MILLIS);
    }

    private static void attribute(String name, String value) {
        Window.current().getDocument().getBody().setAttribute(name, value);
    }

    @JSBody(params = "name", script = "return new URLSearchParams(location.search).get(name) || '';")
    private static native String parameter(String name);
}
