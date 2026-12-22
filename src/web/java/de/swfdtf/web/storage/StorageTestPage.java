package de.swfdtf.web.storage;

import de.swfdtf.platform.IndexedDbBackend;
import de.swfdtf.platform.IndexedDbSaveStore;
import org.teavm.jso.JSBody;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

/** Testseite zu {@code #5438}: läuft als WebAssembly im Browser. */
public final class StorageTestPage {

    private static final String SETTINGS = "{\"lang\":\"de\",\"textSpeed\":42}";

    private StorageTestPage() {
    }

    /**
     * Führt ein Szenario aus.
     *
     * @param args {@code save}, {@code verify}, {@code quota}, {@code commit} oder {@code injected},
     *             optional mit {@code :Bytes}
     */
    public static void main(String[] args) {
        StringBuilder out = new StringBuilder();
        try {
            int split = args[0].indexOf(':');
            run(split < 0 ? args[0] : args[0].substring(0, split),
                    split < 0 ? 3_000_000 : Integer.parseInt(args[0].substring(split + 1)), out);
        } catch (IOException | RuntimeException ex) {
            out.append("error=").append(ex).append('\n');
        }
        publish(out.toString());
    }

    private static void run(String scenario, int bytes, StringBuilder out) throws IOException {
        IndexedDbBackend backend = new BrowserIndexedDbBackend("kagayaki-saves");
        BrowserGameMessages messages = new BrowserGameMessages();
        IndexedDbSaveStore store = new IndexedDbSaveStore(backend, messages);
        switch (scenario) {
            case "save" -> {
                for (int slot = 1; slot <= 20; slot++) {
                    out.append("save").append(slot).append('=').append(store.save("slot-" + slot, data(slot)))
                            .append('\n');
                }
                store.saveSettings(SETTINGS.getBytes(StandardCharsets.UTF_8));
            }
            case "verify" -> {
                int intact = 0;
                for (int slot = 1; slot <= 20; slot++) {
                    if (Arrays.equals(data(slot), store.load("slot-" + slot).orElse(null))) {
                        intact++;
                    }
                }
                out.append("slots=").append(store.slotIds().size()).append('\n');
                out.append("intact=").append(intact).append('\n');
                out.append("settings=").append(SETTINGS.equals(store.loadSettings()
                        .map(b -> new String(b, StandardCharsets.UTF_8)).orElse(""))).append('\n');
            }
            // Früherkennung gegen die echte Schätzung des (künstlich verkleinerten) Browser-Kontingents.
            case "quota" -> {
                out.append("estimate=").append(backend.estimate()).append('\n');
                out.append("result=").append(store.save("big", random(bytes))).append('\n');
                out.append("slots=").append(store.slotIds().size()).append('\n');
            }
            // Die Schätzung wird geschönt, damit erst der Browser beim Commit ablehnt.
            case "commit" -> {
                IndexedDbSaveStore blind = new IndexedDbSaveStore(withEstimate(backend, Long.MAX_VALUE / 200),
                        messages);
                out.append("result=").append(blind.save("big", random(bytes))).append('\n');
                out.append("slots=").append(store.slotIds().size()).append('\n');
            }
            // Ersatz ohne echtes Browser-Kontingent: Schätzung mit kleiner Quota.
            case "injected" -> {
                IndexedDbSaveStore tight = new IndexedDbSaveStore(withEstimate(backend, 1_000), messages);
                out.append("result=").append(tight.save("big", random(50_000))).append('\n');
                out.append("slots=").append(store.slotIds().size()).append('\n');
            }
            default -> throw new IllegalArgumentException(scenario);
        }
    }

    private static IndexedDbBackend withEstimate(IndexedDbBackend backend, long quota) {
        return new IndexedDbBackend() {
            @Override
            public Transaction begin() throws IOException {
                return backend.begin();
            }

            @Override
            public StorageEstimate estimate() {
                return new StorageEstimate(0, quota);
            }
        };
    }

    private static byte[] data(int slot) {
        byte[] data = new byte[20_000 + slot];
        new Random(slot).nextBytes(data);
        return data;
    }

    // Zufallsdaten, damit die Browser sie nicht wegkomprimieren.
    private static byte[] random(int length) {
        byte[] data = new byte[length];
        new Random(length).nextBytes(data);
        return data;
    }

    @JSBody(params = "text", script = """
            const result = document.getElementById('result');
            result.textContent = text;
            result.dataset.done = '1';""")
    private static native void publish(String text);
}
