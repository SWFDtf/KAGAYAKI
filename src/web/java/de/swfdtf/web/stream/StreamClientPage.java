package de.swfdtf.web.stream;

import de.swfdtf.core.StreamControlBackchannel;
import de.swfdtf.core.StreamControlBackchannel.ControlEvent;
import de.swfdtf.core.StreamControlBackchannel.EventKind;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

/**
 * Wiedergabeclient für den Cloud-Stream ({@code #6094}): spielt Bild und Ton per WebRTC ab, sendet Zeiger- und
 * Tasteneingaben über den {@link StreamControlBackchannel} (Datenkanal {@code kag.ctl}) und zeigt die
 * Verbindungsqualität. Die Signalisierung läuft über zwei Textfelder (Angebot einfügen, Antwort kopieren).
 */
public final class StreamClientPage {

    private static StreamControlBackchannel.ClientSender sender;

    private StreamClientPage() {
    }

    /**
     * Baut die Oberfläche auf.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        sender = new StreamControlBackchannel.ClientSender(StreamClientPage::transmit, 32, 100_000_000L);
        setup(StreamClientPage::pointer, StreamClientPage::key, StreamClientPage::receive,
                () -> sender.poll(System.nanoTime()));
    }

    private static void pointer(int kind, int x, int y, int button) {
        EventKind event = kind == 0 ? EventKind.POINTER_DOWN : kind == 1 ? EventKind.POINTER_UP
                : EventKind.POINTER_MOVE;
        sender.offer(new ControlEvent(event, x, y, button, ""));
    }

    private static void key(int kind, int code) {
        sender.offer(new ControlEvent(kind == 0 ? EventKind.KEY_DOWN : EventKind.KEY_UP, 0, 0, code, ""));
    }

    private static void receive(Uint8Array data) {
        byte[] bytes = new byte[data.getLength()];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) data.get(i);
        }
        sender.onDatagram(bytes);
    }

    private static void transmit(byte[] datagram) {
        Uint8Array data = new Uint8Array(datagram.length);
        for (int i = 0; i < datagram.length; i++) {
            data.set(i, (short) (datagram[i] & 0xFF));
        }
        send(data);
    }

    @JSFunctor
    private interface Pointer extends JSObject {
        void handle(int kind, int x, int y, int button);
    }

    @JSFunctor
    private interface Key extends JSObject {
        void handle(int kind, int code);
    }

    @JSFunctor
    private interface Datagram extends JSObject {
        void handle(Uint8Array data);
    }

    @JSFunctor
    private interface Tick extends JSObject {
        void run();
    }

    @JSBody(params = "data", script = "const c = window.kagayakiChannel;"
            + "if (c && c.readyState === 'open') { c.send(data); }")
    private static native void send(Uint8Array data);

    @JSBody(params = {"pointer", "key", "datagram", "tick"}, script = """
            document.head.insertAdjacentHTML('beforeend', '<style>video{display:block;width:100%;max-height:70vh;'
              + 'background:#000;touch-action:none}textarea{width:100%;height:72px;background:#1c1c1e;color:#f5f5f7;'
              + 'border:0;border-radius:12px;padding:8px;box-sizing:border-box}</style>');
            const app = document.getElementById('app');
            app.innerHTML = '<video autoplay playsinline muted tabindex="0" aria-label="Spielbild"></video>'
              + '<div id="quality" role="status">Nicht verbunden</div>'
              + '<textarea id="offer" aria-label="Angebot des Hosts" placeholder="Angebot (SDP) einfügen"></textarea>'
              + '<button id="connect">Verbinden</button><button id="sound">Ton an</button>'
              + '<textarea id="answer" aria-label="Antwort an den Host" readonly></textarea>';
            const video = app.querySelector('video');
            const quality = document.getElementById('quality');
            document.getElementById('sound').onclick = () => { video.muted = false; video.play(); };
            // Zeigerkoordinaten in Pixeln des gestreamten Bildes (Letterbox herausgerechnet).
            const emit = (kind, e) => {
              const box = video.getBoundingClientRect();
              const w = video.videoWidth || 1, h = video.videoHeight || 1;
              const scale = Math.min(box.width / w, box.height / h);
              const x = Math.round((e.clientX - box.left - (box.width - w * scale) / 2) / scale);
              const y = Math.round((e.clientY - box.top - (box.height - h * scale) / 2) / scale);
              if (x >= 0 && y >= 0 && x < w && y < h) { pointer(kind, x, y, e.button < 0 ? 0 : e.button); }
            };
            video.addEventListener('pointerdown', e => { video.focus(); emit(0, e); });
            video.addEventListener('pointerup', e => emit(1, e));
            video.addEventListener('pointermove', e => emit(2, e));
            video.addEventListener('keydown', e => { e.preventDefault(); key(0, e.keyCode); });
            video.addEventListener('keyup', e => { e.preventDefault(); key(1, e.keyCode); });
            setInterval(() => tick(), 16);
            document.getElementById('connect').onclick = async () => {
              const pc = new RTCPeerConnection();
              pc.ontrack = e => {
                if (video.srcObject !== e.streams[0]) { video.srcObject = e.streams[0]; video.play(); }
              };
              pc.ondatachannel = e => {
                window.kagayakiChannel = e.channel;
                e.channel.binaryType = 'arraybuffer';
                e.channel.onmessage = m => datagram(new Uint8Array(m.data));
              };
              await pc.setRemoteDescription({ type: 'offer', sdp: document.getElementById('offer').value });
              await pc.setLocalDescription(await pc.createAnswer());
              if (pc.iceGatheringState !== 'complete') {
                // WebKit meldet "complete" nicht immer; nach 3 s gelten die bis dahin gesammelten Kandidaten.
                await new Promise(done => {
                  setTimeout(done, 3000);
                  pc.addEventListener('icegatheringstatechange', () => pc.iceGatheringState === 'complete' && done());
                });
              }
              document.getElementById('answer').value = pc.localDescription.sdp;
              let last = null;
              setInterval(async () => {
                let frames = 0, bytes = 0, lost = 0, received = 0, rtt = null;
                (await pc.getStats()).forEach(s => {
                  if (s.type === 'inbound-rtp') {
                    bytes += s.bytesReceived || 0; lost += s.packetsLost || 0; received += s.packetsReceived || 0;
                    if (s.kind === 'video') { frames = s.framesDecoded || 0; }
                  }
                  if (s.type === 'candidate-pair' && s.state === 'succeeded' && s.currentRoundTripTime != null) {
                    rtt = Math.round(s.currentRoundTripTime * 1000);
                  }
                });
                const now = performance.now();
                if (last) {
                  const seconds = (now - last.now) / 1000;
                  const fps = Math.round((frames - last.frames) / seconds);
                  const kbit = Math.round((bytes - last.bytes) * 8 / seconds / 1000);
                  const loss = lost / Math.max(1, lost + received) * 100;
                  const grade = pc.connectionState !== 'connected' || fps === 0 ? 'Unterbrochen'
                    : loss > 5 || rtt > 150 || fps < 20 ? 'Schlecht'
                    : loss > 1 || rtt > 80 || fps < 45 ? 'Mittel' : 'Gut';
                  quality.textContent = grade + ' · ' + fps + ' Bilder/s · ' + kbit + ' kbit/s · Verlust '
                    + loss.toFixed(1) + ' %' + (rtt === null ? '' : ' · ' + rtt + ' ms');
                  quality.dataset.fps = fps;
                }
                last = { now, frames, bytes };
              }, 1000);
            };""")
    private static native void setup(Pointer pointer, Key key, Datagram datagram, Tick tick);
}
