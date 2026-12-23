package de.swfdtf.web.online;

import de.swfdtf.net.DatagramLink;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

/**
 * P2P-Verbindung zweier Browser über WebRTC-Datenkanäle ({@code #5080}), signalisiert durch
 * {@link de.swfdtf.net.WebRtcSignalingServer}. {@link #send} nutzt den unzuverlässigen Kanal (Grundlage für
 * {@link de.swfdtf.net.KagTransport}), {@link #sendReliable} den zuverlässigen und geordneten.
 */
public final class WebRtcTransport implements DatagramLink {

    private final JSObject peer;

    /**
     * Tritt einem Raum bei; der zweite Teilnehmer löst den Verbindungsaufbau aus.
     *
     * @param signalingUrl Adresse des Signalisierungsdienstes
     * @param room         Raumname
     * @param iceServer    STUN/TURN-Adresse für den Weg durch NAT oder Leertext (nur LAN-Kandidaten)
     */
    public WebRtcTransport(String signalingUrl, String room, String iceServer) {
        peer = connect(signalingUrl, room, iceServer);
    }

    /**
     * Ob beide Kanäle offen sind.
     *
     * @return {@code true}, wenn verbunden
     */
    public boolean isOpen() {
        return opened(peer);
    }

    /**
     * Aufbauzeit vom Angebot bis zu beiden offenen Kanälen.
     *
     * @return Millisekunden oder {@code -1}
     */
    public double setupMillis() {
        return millis(peer);
    }

    /**
     * Fehlertext der Signalisierung oder des Aufbaus.
     *
     * @return Fehler oder Leertext
     */
    public String error() {
        return failure(peer);
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        post(peer, "unreliable", Bytes.toJs(data, length));
    }

    /**
     * Sendet über den zuverlässigen Kanal.
     *
     * @param data Nutzdaten
     */
    public void sendReliable(byte[] data) {
        post(peer, "reliable", Bytes.toJs(data, data.length));
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        return Bytes.copy(poll(peer), dst);
    }

    @Override
    public void close() {
        shut(peer);
    }

    @JSBody(params = {"url", "room", "ice"}, script = """
            const peer = { inbox: [], channels: {}, open: false, millis: -1, error: '' };
            const pc = new RTCPeerConnection({ iceServers: ice ? [{ urls: ice }] : [] });
            const ws = new WebSocket(url);
            let start = 0, open = 0, chain = Promise.resolve();
            const early = [];
            const signal = d => ws.send('signal ' + JSON.stringify(d));
            const wire = c => {
              c.binaryType = 'arraybuffer';
              peer.channels[c.label] = c;
              c.onmessage = e => { if (peer.inbox.length < 1024) peer.inbox.push(new Uint8Array(e.data)); };
              c.onopen = () => { if (++open === 2) { peer.millis = performance.now() - start; peer.open = true; } };
            };
            pc.onicecandidate = e => { if (e.candidate) signal({ ice: e.candidate.toJSON() }); };
            pc.ondatachannel = e => wire(e.channel);
            const handle = async m => {
              if (m === 'peer') {
                start = performance.now();
                wire(pc.createDataChannel('unreliable', { ordered: false, maxRetransmits: 0 }));
                wire(pc.createDataChannel('reliable'));
                await pc.setLocalDescription(await pc.createOffer());
                signal({ sdp: pc.localDescription.toJSON() });
              } else if (m.startsWith('signal ')) {
                const data = JSON.parse(m.slice(7));
                if (data.sdp) {
                  if (!start) start = performance.now();
                  await pc.setRemoteDescription(data.sdp);
                  if (data.sdp.type === 'offer') {
                    await pc.setLocalDescription(await pc.createAnswer());
                    signal({ sdp: pc.localDescription.toJSON() });
                  }
                  for (const candidate of early.splice(0)) await pc.addIceCandidate(candidate);
                } else if (pc.remoteDescription) {
                  await pc.addIceCandidate(data.ice);
                } else {
                  early.push(data.ice);
                }
              } else if (m.startsWith('error')) {
                peer.error = m;
              }
            };
            ws.onopen = () => ws.send('join ' + room);
            ws.onmessage = e => { chain = chain.then(() => handle(e.data)).catch(x => { peer.error = String(x); }); };
            peer.close = () => { pc.close(); ws.close(); };
            return peer;""")
    private static native JSObject connect(String url, String room, String ice);

    @JSBody(params = "peer", script = "return peer.open;")
    private static native boolean opened(JSObject peer);

    @JSBody(params = "peer", script = "return peer.millis;")
    private static native double millis(JSObject peer);

    @JSBody(params = "peer", script = "return peer.error;")
    private static native String failure(JSObject peer);

    @JSBody(params = {"peer", "label", "data"}, script = """
            const channel = peer.channels[label];
            if (channel && channel.readyState === 'open') channel.send(data);""")
    private static native void post(JSObject peer, String label, Uint8Array data);

    @JSBody(params = "peer", script = "return peer.inbox.shift() || null;")
    private static native Uint8Array poll(JSObject peer);

    @JSBody(params = "peer", script = "peer.close();")
    private static native void shut(JSObject peer);
}
