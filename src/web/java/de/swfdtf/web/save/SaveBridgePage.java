package de.swfdtf.web.save;

import de.swfdtf.state.EphemeralBrowserWasmSaveBridge;
import org.teavm.jso.JSBody;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;

/**
 * Testseite {@code #2421}: schreibt und lädt 50 MB über die {@link EphemeralBrowserWasmSaveBridge} in OPFS und
 * IndexedDB und misst die längste Lücke eines Hauptthread-Takts.
 */
public final class SaveBridgePage {

    private static final int MEGABYTE = 1 << 20;

    private SaveBridgePage() {
    }

    /**
     * Startet die Messung; Ergebnis steht in {@code body[data-result]}.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        StringBuilder out = new StringBuilder();
        byte[] blob = new byte[50 * MEGABYTE];
        for (int i = 0; i < blob.length; i++) {
            blob[i] = (byte) (i * 31 + (i >>> 11));
        }
        OpfsChunkStore opfs = OpfsChunkStore.openIfSupported();
        if (opfs == null) {
            out.append("opfs=nicht verfügbar\n");
        } else {
            measure("opfs", opfs, blob, out);
        }
        try {
            measure("indexeddb", new IndexedDbChunkStore("kagayaki-bridge"), blob, out);
        } catch (IOException ex) {
            out.append("indexeddb=").append(ex.getMessage()).append('\n');
        }
        publish(out.toString());
    }

    private static void measure(String name, EphemeralBrowserWasmSaveBridge.ChunkStore store, byte[] blob,
                                StringBuilder out) {
        var bridge = new EphemeralBrowserWasmSaveBridge(store, MEGABYTE, SaveBridgePage::yieldMainThread);
        try {
            startHeartbeat();
            Thread.sleep(50);
            double start = now();
            int segments = bridge.save("auto", Map.of("blob", blob, "chapter", 3));
            double saved = now();
            Map<String, Object> loaded = bridge.load("auto");
            double done = now();
            boolean equal = Arrays.equals(blob, (byte[]) loaded.get("blob")) && loaded.get("chapter").equals(3);
            out.append(name).append('=').append(equal ? "ok" : "ungleich").append(' ').append(segments)
                    .append(" Segmente, speichern ").append((int) (saved - start)).append(" ms, laden ")
                    .append((int) (done - saved)).append(" ms, längste Lücke ").append(stopHeartbeat())
                    .append(" ms\n");
        } catch (IOException | InterruptedException ex) {
            out.append(name).append('=').append(ex.getMessage()).append('\n');
        }
    }

    private static void yieldMainThread() {
        try {
            Thread.sleep(1);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    @JSBody(script = "return performance.now();")
    private static native double now();

    @JSBody(script = "let last = performance.now(); window.gap = 0; window.beat = setInterval(() => {"
            + " const t = performance.now(); window.gap = Math.max(window.gap, t - last); last = t; }, 4);")
    private static native void startHeartbeat();

    @JSBody(script = "clearInterval(window.beat); return Math.round(window.gap);")
    private static native int stopHeartbeat();

    @JSBody(params = "text", script = "document.body.dataset.result = text;")
    private static native void publish(String text);
}
