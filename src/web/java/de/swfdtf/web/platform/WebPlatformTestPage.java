package de.swfdtf.web.platform;

import de.swfdtf.platform.AudioUnlockGate;
import de.swfdtf.platform.BrowserFullscreenBinder;
import de.swfdtf.platform.DisplayModeController;
import de.swfdtf.platform.RangeVpakSource;
import de.swfdtf.platform.WasmHeapMonitor;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * TeaVM-Testseite für die Browser-Stufen W1 ({@code #5463}, {@code #5465}, {@code #5468}, {@code #5504},
 * {@code #5505}, {@code #5439}). Der Fall steht im URL-Hash ({@code index.html#fullscreen} usw.); Ergebnisse
 * stehen als {@code data-*}-Attribute am {@code <body>}, zuletzt {@code data-done="1"}.
 *
 * <p>Alle Fälle sind echte TeaVM-Übersetzungen der Kern-Klassen aus {@code src/main/java/de/swfdtf/platform}.</p>
 */
public final class WebPlatformTestPage {

    /** Beispielzeile mit Sonderzeichen, wie sie aus dem Studio kopiert wird. */
    public static final String SAMPLE = "Zeile: äöü ß € 😀 \"q\" <&> 'x'";

    private static final long CHUNK = 64L << 20;
    private static final long HEAP_LIMIT = 2L << 30;

    private WebPlatformTestPage() {
    }

    /**
     * Einstieg. Wählt den Fall aus dem URL-Hash.
     *
     * @param args nicht verwendet
     */
    public static void main(String[] args) {
        String name = hash();
        try {
            switch (name) {
                case "fullscreen" -> fullscreen();
                case "audio" -> audio();
                case "clipboard" -> clipboard();
                case "url" -> url();
                case "heap" -> heap();
                case "range" -> range();
                default -> throw new IllegalArgumentException("Unbekannter Fall: " + name);
            }
        } catch (RuntimeException | IOException ex) {
            report("error", String.valueOf(ex));
            report("done", "1");
        }
    }

    private static void fullscreen() {
        WebDisplayBackend backend = new WebDisplayBackend();
        DisplayModeController controller = new DisplayModeController(backend, false);
        BrowserFullscreenBinder binder = new BrowserFullscreenBinder(controller, 0);
        addButton("fs", "Vollbild");
        addButton("lock", "Zeiger sperren");
        onClick("fs", () -> {
            binder.requestFullscreen(true);
            report("mode", controller.mode().name());
        });
        onClick("lock", () -> {
            report("lockrequest", String.valueOf(binder.requestPointerLock(true)));
            requestPointerLock("lock");
        });
        onFullscreenChange(fullscreen -> {
            binder.onFullscreenChanged(fullscreen);
            report("fs", String.valueOf(fullscreen));
            report("mode", controller.mode().name());
        });
        onPointerLockChange(locked -> {
            binder.onPointerLockChanged(locked);
            report("locked", String.valueOf(binder.pointerLocked()));
        });
        report("ready", "1");
    }

    private static void audio() {
        WebAudioUnlock audio = new WebAudioUnlock();
        report("pre", audio.state());
        AudioUnlockGate gate = new AudioUnlockGate(audio);
        addButton("start", AudioUnlockGate.PROMPT_TEXT);
        gate.whenUnlocked(() -> {
            audio.playTone();
            report("tonems", String.valueOf(elapsedSinceClick()));
        });
        audio.onRunning(() -> report("runningms", String.valueOf(elapsedSinceClick())));
        onClick("start", () -> {
            markClick();
            gate.onUserGesture();
            removeElement("start");
            report("prompt", String.valueOf(gate.promptVisible()));
        });
        report("ready", "1");
    }

    private static void clipboard() {
        WebClipboard clipboard = new WebClipboard();
        addButton("copy", "Kopieren");
        addButton("paste", "Einfügen");
        onClick("copy", () -> clipboard.copy(SAMPLE, (error, unused) ->
                report("copy", error == null ? "ok" : error)));
        onClick("paste", () -> clipboard.paste((error, text) ->
                report("paste", error == null ? (text == null ? "" : text) : error)));
        report("ready", "1");
    }

    private static void url() {
        WebUrlOpener opener = new WebUrlOpener();
        addButton("https", "Hilfe öffnen");
        addButton("file", "Datei öffnen");
        onClick("https", () -> report("https", attempt(opener, "https://kagayaki.test/hilfe")));
        onClick("file", () -> report("file", attempt(opener, "file:///etc/hosts")));
        report("ready", "1");
    }

    private static void heap() {
        List<byte[]> chunks = new ArrayList<>();
        int[] evictions = {0};
        WasmHeapMonitor monitor = new WasmHeapMonitor(HEAP_LIMIT, 0.75, 0.5, message -> {
            evictions[0]++;
            report("lastmsg", message);
        });
        monitor.register(new WasmHeapMonitor.EvictableCache() {
            @Override
            public String name() {
                return "assets";
            }

            @Override
            public long sizeBytes() {
                return chunks.size() * CHUNK;
            }

            @Override
            public long evict(long bytes) {
                long freed = 0;
                while (freed < bytes && !chunks.isEmpty()) {
                    chunks.remove(chunks.size() - 1);
                    freed += CHUNK;
                }
                return freed;
            }
        });
        long allocated = 0;
        long peak = 0;
        for (long i = 0; i < HEAP_LIMIT / CHUNK; i++) {
            chunks.add(new byte[(int) CHUNK]);
            allocated += CHUNK;
            peak = Math.max(peak, chunks.size() * CHUNK);
            monitor.onHeapSize(chunks.size() * CHUNK);
        }
        report("allocated", String.valueOf(allocated));
        report("peak", String.valueOf(peak));
        report("evictions", String.valueOf(evictions[0]));
        report("heapend", String.valueOf(chunks.size() * CHUNK));
        report("done", "1");
    }

    private static void range() throws IOException {
        WebRangeFetcher fetcher = new WebRangeFetcher();
        RangeVpakSource source = new RangeVpakSource(URI.create("game.vpak"), fetcher);
        byte[] title = source.read("assets/title.bin");
        report("title", String.valueOf(title.length));
        report("transferred", String.valueOf(source.bytesTransferred()));
        report("requests", String.valueOf(source.requestCount()));
        report("received", String.valueOf(fetcher.bytesReceived()));
        report("done", "1");
    }

    private static String attempt(WebUrlOpener opener, String url) {
        try {
            return "geoeffnet:" + opener.open(url);
        } catch (SecurityException ex) {
            return "abgewiesen:" + ex.getMessage();
        }
    }

    private static String hash() {
        String hash = currentHash();
        return hash.isEmpty() ? "" : hash.substring(1);
    }

    @JSFunctor
    private interface Click extends JSObject {
        void run();
    }

    @JSFunctor
    private interface Flag extends JSObject {
        void changed(boolean value);
    }

    @JSBody(script = "return location.hash;")
    private static native String currentHash();

    @JSBody(params = {"key", "value"}, script = "document.body.dataset[key] = value;")
    private static native void report(String key, String value);

    @JSBody(params = {"id", "label"}, script = """
            const b = document.createElement('button');
            b.id = id;
            b.textContent = label;
            b.style.minHeight = '44px';
            document.getElementById('app').appendChild(b);""")
    private static native void addButton(String id, String label);

    @JSBody(params = "id", script = "const e = document.getElementById(id); if (e) { e.remove(); }")
    private static native void removeElement(String id);

    @JSBody(params = {"id", "handler"},
            script = "document.getElementById(id).addEventListener('click', () => handler());")
    private static native void onClick(String id, Click handler);

    @JSBody(params = "id", script = """
            const p = document.getElementById(id).requestPointerLock();
            if (p && p.catch) { p.catch(e => { document.body.dataset.lockerror = String(e); }); }""")
    private static native void requestPointerLock(String id);

    @JSBody(params = "listener", script = """
            document.addEventListener('fullscreenchange', () => listener(!!document.fullscreenElement));""")
    private static native void onFullscreenChange(Flag listener);

    @JSBody(params = "listener", script = """
            document.addEventListener('pointerlockchange', () => listener(!!document.pointerLockElement));""")
    private static native void onPointerLockChange(Flag listener);

    @JSBody(script = "window.__clickAt = performance.now();")
    private static native void markClick();

    @JSBody(script = "return performance.now() - (window.__clickAt || 0);")
    private static native double elapsedSinceClick();
}
