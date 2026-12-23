package de.swfdtf.web.online;

import de.swfdtf.net.DatagramLink;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

/**
 * Browser-Seite von {@link de.swfdtf.net.WebSocketTransport} ({@code #5079}): eine Binärnachricht je Datagramm,
 * darüber läuft unverändert {@link de.swfdtf.net.KagTransport}.
 */
public final class BrowserWebSocketTransport implements DatagramLink {

    private final JSObject socket;

    /**
     * Baut die Verbindung auf.
     *
     * @param url Adresse ({@code ws://…})
     */
    public BrowserWebSocketTransport(String url) {
        socket = open(url);
    }

    /**
     * Ob die Verbindung steht.
     *
     * @return {@code true} nach erfolgreichem Aufbau
     */
    public boolean isOpen() {
        return ready(socket);
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        if (ready(socket)) {
            post(socket, Bytes.toJs(data, length));
        }
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        return Bytes.copy(poll(socket), dst);
    }

    @Override
    public void close() {
        shut(socket);
    }

    @JSBody(params = "url", script = """
            const socket = new WebSocket(url);
            socket.binaryType = 'arraybuffer';
            socket.inbox = [];
            socket.onmessage = e => { if (socket.inbox.length < 1024) socket.inbox.push(new Uint8Array(e.data)); };
            return socket;""")
    private static native JSObject open(String url);

    @JSBody(params = "socket", script = "return socket.readyState === 1;")
    private static native boolean ready(JSObject socket);

    @JSBody(params = {"socket", "data"}, script = "socket.send(data);")
    private static native void post(JSObject socket, Uint8Array data);

    @JSBody(params = "socket", script = "return socket.inbox.shift() || null;")
    private static native Uint8Array poll(JSObject socket);

    @JSBody(params = "socket", script = "socket.close();")
    private static native void shut(JSObject socket);
}
