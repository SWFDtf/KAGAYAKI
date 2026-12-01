package de.swfdtf.core;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import dev.onvoid.webrtc.RTCPeerConnectionState;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #6048}: Eine Testsitzung läuft in einem echten Browser (Chromium über Playwright) mit unter
 * 80 ms Ende-zu-Ende-Latenz. Host und Browser laufen auf demselben Rechner und verbinden sich über dessen
 * LAN-Schnittstelle (ICE-Host-Kandidaten, kein TURN).
 *
 * <p>Messung: Der headless {@link CloudStreamHost.FrameRenderer} schreibt die Frame-Nummer als 16-Bit-Balkencode
 * (plus Komplement zur Prüfung) ins Bild und merkt sich die Wanduhrzeit der Abgabe an libwebrtc. Der Browser
 * dekodiert jeden präsentierten Frame per {@code requestVideoFrameCallback} + Canvas und notiert
 * {@code performance.timeOrigin + now}. Latenz = Präsentation im Browser − Abgabe im Host (gleiche Systemuhr),
 * also Rendern → Kodieren → RTP/LAN → Jitterbuffer → Dekodieren → Präsentieren.</p>
 */
class CloudStreamHostTest {

    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final int BLOCK = 64;
    private static final int PITCH = 80;

    private static final String CLIENT = """
            async (offer) => {
              window.samples = [];
              window.seen = new Set();
              const pc = new RTCPeerConnection();
              window.pc = pc;
              const video = document.createElement('video');
              video.muted = true; video.autoplay = true; video.playsInline = true;
              document.body.appendChild(video);
              const canvas = document.createElement('canvas');
              canvas.width = %1$d; canvas.height = %2$d;
              const g = canvas.getContext('2d', { willReadFrequently: true });
              const decode = (row) => {
                const px = g.getImageData(0, row, canvas.width, 1).data;
                let v = 0;
                for (let bit = 0; bit < 16; bit++) {
                  if (px[(bit * %3$d + %4$d / 2) * 4] > 128) v |= (1 << bit);
                }
                return v;
              };
              const onFrame = (now, meta) => {
                g.drawImage(video, 0, 0, canvas.width, canvas.height);
                const id = decode(%4$d / 2);
                const check = decode(%4$d + %4$d / 2);
                if (((id ^ check) & 0xFFFF) === 0xFFFF && !window.seen.has(id)) {
                  window.seen.add(id);
                  window.samples.push([id, performance.timeOrigin + now]);
                }
                video.requestVideoFrameCallback(onFrame);
              };
              pc.ontrack = (e) => {
                if (e.track.kind === 'video') {
                  video.srcObject = e.streams[0];
                  video.play();
                  video.requestVideoFrameCallback(onFrame);
                }
              };
              await pc.setRemoteDescription({ type: 'offer', sdp: offer });
              await pc.setLocalDescription(await pc.createAnswer());
              if (pc.iceGatheringState !== 'complete') {
                await new Promise(r => pc.addEventListener('icegatheringstatechange',
                  () => pc.iceGatheringState === 'complete' && r()));
              }
              return pc.localDescription.sdp;
            }
            """.formatted(WIDTH, HEIGHT, PITCH, BLOCK);

    private static final String STATS = """
            async () => {
              const out = { video: 0, audio: 0, audioBytes: 0, state: window.pc.connectionState, codec: '' };
              const report = await window.pc.getStats();
              report.forEach(s => {
                if (s.type === 'inbound-rtp' && s.kind === 'video') out.video = s.framesDecoded || 0;
                if (s.type === 'inbound-rtp' && s.kind === 'audio') {
                  out.audio = s.packetsReceived || 0; out.audioBytes = s.bytesReceived || 0;
                }
                if (s.type === 'codec' && s.mimeType && s.mimeType.startsWith('video')) out.codec = s.mimeType;
              });
              return out;
            }
            """;

    /** Headless „Spielszene": wandernder Verlauf plus Balkencode der Frame-Nummer (Zeile 1) und Komplement. */
    private static void renderScene(long index, ByteBuffer y, int strideY, ByteBuffer u, int strideU, ByteBuffer v,
                                    int strideV) {
        int id = (int) (index & 0xFFFF);
        for (int row = 0; row < HEIGHT; row++) {
            int base = row * strideY;
            for (int x = 0; x < WIDTH; x++) {
                y.put(base + x, (byte) (32 + ((x + row + index * 6) & 0x7F)));
            }
        }
        for (int bit = 0; bit < 16; bit++) {
            byte on = ((id >>> bit) & 1) != 0 ? (byte) 235 : (byte) 16;
            byte off = on == (byte) 235 ? (byte) 16 : (byte) 235;
            for (int row = 0; row < BLOCK; row++) {
                for (int x = bit * PITCH; x < bit * PITCH + BLOCK; x++) {
                    y.put(row * strideY + x, on);
                    y.put((row + BLOCK) * strideY + x, off);
                }
            }
        }
        for (int row = 0; row < HEIGHT / 2; row++) {
            for (int x = 0; x < WIDTH / 2; x++) {
                u.put(row * strideU + x, (byte) 128);
                v.put(row * strideV + x, (byte) 128);
            }
        }
    }

    /**
     * Akzeptanz {@code #6048}: Bild und Ton kommen im Browser an; Median und 95. Perzentil der
     * Ende-zu-Ende-Latenz liegen unter 80 ms (720p, 60 fps, ~6 s Messfenster nach 2 s Anlauf).
     */
    @Test
    void browserSessionReceivesVideoAndAudioWithLatencyBelowEightyMilliseconds() {
        Map<Integer, Long> sentAtMillis = new ConcurrentHashMap<>();
        CloudStreamHost.Settings settings = new CloudStreamHost.Settings(WIDTH, HEIGHT, 60, 6_000_000);
        CloudStreamHost.FrameRenderer renderer = (index, y, sy, u, su, v, sv) -> {
            renderScene(index, y, sy, u, su, v, sv);
            sentAtMillis.put((int) (index & 0xFFFF), System.currentTimeMillis());
        };
        CloudStreamHost.AudioRenderer tone = (chunk, pcm) -> {
            for (int i = 0; i < pcm.length; i++) {
                long sample = chunk * pcm.length + i;
                pcm[i] = (short) (8_000 * Math.sin(2 * Math.PI * 440 * sample / CloudStreamHost.AUDIO_SAMPLE_RATE));
            }
        };
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true)
                     .setArgs(List.of("--autoplay-policy=no-user-gesture-required",
                             "--disable-features=WebRtcHideLocalIpsWithMdns")));
             CloudStreamHost host = new CloudStreamHost(settings, renderer, tone)) {
            Page page = browser.newPage();
            page.setContent("<!doctype html><html><body style='margin:0'></body></html>");
            String offer = host.createOffer();
            String answer = (String) page.evaluate(CLIENT, offer);
            host.acceptAnswer(answer);
            host.start();

            page.waitForTimeout(2_000);
            page.evaluate("() => { window.samples = []; }");
            page.waitForTimeout(6_000);
            @SuppressWarnings("unchecked")
            List<List<Number>> samples = (List<List<Number>>) page.evaluate("() => window.samples");
            @SuppressWarnings("unchecked")
            Map<String, Object> stats = (Map<String, Object>) page.evaluate(STATS);

            assertEquals(RTCPeerConnectionState.CONNECTED, host.connectionState());
            long[] latencies = samples.stream()
                    .filter(s -> sentAtMillis.containsKey(s.get(0).intValue()))
                    .mapToLong(s -> Math.round(s.get(1).doubleValue()) - sentAtMillis.get(s.get(0).intValue()))
                    .sorted().toArray();
            assertTrue(latencies.length >= 150, "zu wenige dekodierte Frames im Browser: " + latencies.length);
            long median = latencies[latencies.length / 2];
            long p95 = latencies[(int) (latencies.length * 0.95)];
            System.out.printf(Locale.ROOT, "[#6048] %s %dx%d@%d: %d Frames, Latenz min %d / Median %d / p95 %d / "
                            + "max %d ms; Audio %s Pakete (%s Byte), Host %d Frames / %d Tonblöcke, %s%n",
                    stats.get("codec"), WIDTH, HEIGHT, settings.fps(), latencies.length, latencies[0], median, p95,
                    latencies[latencies.length - 1], stats.get("audio"), stats.get("audioBytes"), host.framesSent(),
                    host.audioChunksSent(), Arrays.toString(Arrays.copyOf(latencies, Math.min(5, latencies.length))));
            assertTrue(((Number) stats.get("audio")).intValue() > 100, "kein Ton im Browser angekommen: " + stats);
            assertTrue(latencies[0] >= 0, "Uhrenfehler: negative Latenz");
            assertTrue(median < 80, "Median " + median + " ms ≥ 80 ms");
            assertTrue(p95 < 80, "p95 " + p95 + " ms ≥ 80 ms");
        }
    }
}
