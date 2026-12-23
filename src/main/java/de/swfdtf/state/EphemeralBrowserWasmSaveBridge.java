package de.swfdtf.state;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Streaming-fähige {@code KStateV2}-Speicherbrücke für Wasm-/Browser-Builds ({@code #2421}).
 *
 * <p>Ein Spielstand wird in Segmente zerlegt, die je ein eigener, prüfsummengesicherter {@link KStateV2Codec}-Container
 * sind. Große {@code byte[]}-Werte verteilen sich auf mehrere Segmente; alle anderen Werte bleiben ungeteilt. Nach
 * jedem Segment läuft {@code pause}, damit ein Browser-Build den Hauptthread freigibt. Das Manifest wird zuletzt
 * geschrieben: Bis dahin bleibt der vorige Stand lesbar. Die Ablage (OPFS, IndexedDB, Speicher im Test) liefert
 * ein {@link ChunkStore}.</p>
 */
public final class EphemeralBrowserWasmSaveBridge {

    private static final String SEGMENTS = "segments";
    private static final String GENERATION = "generation";
    private static final String WHOLE = "W:";
    private static final String PART = "P:";

    /** Schlüssel-Byte-Ablage; Aufrufe dürfen den aufrufenden (nicht den Haupt-)Thread blockieren. */
    public interface ChunkStore {

        /**
         * Schreibt oder ersetzt einen Block.
         *
         * @param key  Schlüssel
         * @param data Inhalt
         * @throws IOException bei Schreibfehlern
         */
        void put(String key, byte[] data) throws IOException;

        /**
         * Liest einen Block.
         *
         * @param key Schlüssel
         * @return Inhalt oder {@code null}, wenn der Schlüssel fehlt
         * @throws IOException bei Lesefehlern
         */
        byte[] get(String key) throws IOException;

        /**
         * Löscht einen Block, falls vorhanden.
         *
         * @param key Schlüssel
         * @throws IOException bei Fehlern
         */
        void delete(String key) throws IOException;
    }

    private final ChunkStore store;
    private final int chunkBytes;
    private final Runnable pause;

    /**
     * Erzeugt die Brücke.
     *
     * @param store      Ablage
     * @param chunkBytes Zielgröße eines Segments in Byte ({@code >= 1024})
     * @param pause      läuft nach jedem Segment (gibt im Browser den Hauptthread frei)
     * @throws IllegalArgumentException bei zu kleiner Segmentgröße
     */
    public EphemeralBrowserWasmSaveBridge(ChunkStore store, int chunkBytes, Runnable pause) {
        this.store = Objects.requireNonNull(store, "store");
        this.pause = Objects.requireNonNull(pause, "pause");
        if (chunkBytes < 1024) {
            throw new IllegalArgumentException("chunkBytes must be >= 1024");
        }
        this.chunkBytes = chunkBytes;
    }

    /**
     * Schreibt einen Spielstand segmentweise.
     *
     * @param slot  Slot-Name ohne {@code /}
     * @param state Werte in den von {@link KStateV2Codec} unterstützten Typen
     * @return Anzahl geschriebener Segmente
     * @throws IOException bei Ablagefehlern (der vorige Stand bleibt erhalten)
     */
    public int save(String slot, Map<String, ?> state) throws IOException {
        Map<String, Object> previous = manifest(slot);
        long generation = previous == null ? 0 : (Long) previous.get(GENERATION) + 1;
        Writer writer = new Writer(slot + "/" + generation + "/");
        for (Map.Entry<String, ?> entry : new TreeMap<String, Object>(state).entrySet()) {
            if (entry.getValue() instanceof byte[] bytes && bytes.length > chunkBytes) {
                for (int from = 0; from < bytes.length; from += chunkBytes) {
                    int to = Math.min(bytes.length, from + chunkBytes);
                    writer.add(PART + from + ":" + bytes.length + ":" + entry.getKey(),
                            Arrays.copyOfRange(bytes, from, to), to - from);
                }
            } else {
                writer.add(WHOLE + entry.getKey(), entry.getValue(), sizeOf(entry.getValue()));
            }
        }
        writer.flush();
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put(GENERATION, generation);
        manifest.put(SEGMENTS, writer.count);
        store.put(manifestKey(slot), new KStateV2Codec().encode(manifest));
        if (previous != null) {
            for (int i = 0; i < (Integer) previous.get(SEGMENTS); i++) {
                store.delete(slot + "/" + (generation - 1) + "/" + i);
                pause.run();
            }
        }
        return writer.count;
    }

    /**
     * Lädt einen Spielstand segmentweise.
     *
     * @param slot Slot-Name
     * @return Werte oder {@code null}, wenn der Slot leer ist
     * @throws IOException               bei Ablagefehlern oder fehlenden Segmenten
     * @throws CorruptSaveHeaderException bei beschädigten Segmenten
     */
    public Map<String, Object> load(String slot) throws IOException {
        Map<String, Object> manifest = manifest(slot);
        if (manifest == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        KStateV2Codec codec = new KStateV2Codec();
        String prefix = slot + "/" + manifest.get(GENERATION) + "/";
        for (int i = 0; i < (Integer) manifest.get(SEGMENTS); i++) {
            byte[] segment = store.get(prefix + i);
            if (segment == null) {
                throw new IOException("Segment fehlt: " + prefix + i);
            }
            for (Map.Entry<String, Object> entry : codec.decode(segment).values().entrySet()) {
                String key = entry.getKey();
                if (key.startsWith(WHOLE)) {
                    out.put(key.substring(WHOLE.length()), entry.getValue());
                } else {
                    join(out, key.substring(PART.length()), (byte[]) entry.getValue());
                }
            }
            pause.run();
        }
        return out;
    }

    // Teilschlüssel "offset:gesamtlänge:schlüssel".
    private static void join(Map<String, Object> out, String spec, byte[] part) throws IOException {
        int first = spec.indexOf(':');
        int second = spec.indexOf(':', first + 1);
        int offset = Integer.parseInt(spec.substring(0, first));
        int total = Integer.parseInt(spec.substring(first + 1, second));
        byte[] target = (byte[]) out.computeIfAbsent(spec.substring(second + 1), k -> new byte[total]);
        if (offset < 0 || offset + part.length > target.length) {
            throw new IOException("Teil passt nicht: " + spec);
        }
        System.arraycopy(part, 0, target, offset, part.length);
    }

    private Map<String, Object> manifest(String slot) throws IOException {
        if (slot.indexOf('/') >= 0) {
            throw new IllegalArgumentException("slot must not contain '/': " + slot);
        }
        byte[] data = store.get(manifestKey(slot));
        return data == null ? null : new KStateV2Codec().decode(data).values();
    }

    private static String manifestKey(String slot) {
        return slot + "/manifest";
    }

    private static int sizeOf(Object value) {
        if (value instanceof byte[] bytes) {
            return bytes.length;
        }
        return value instanceof String s ? s.length() * 3 : 8;
    }

    /** Sammelt Einträge, bis ein Segment voll ist. */
    private final class Writer {

        private final String prefix;
        private final KStateV2Codec codec = new KStateV2Codec();
        private final List<String> keys = new ArrayList<>();
        private final List<Object> values = new ArrayList<>();
        private int bytes;
        private int count;

        private Writer(String prefix) {
            this.prefix = prefix;
        }

        private void add(String key, Object value, int size) throws IOException {
            if (!keys.isEmpty() && bytes + size > chunkBytes) {
                flush();
            }
            keys.add(key);
            values.add(value);
            bytes += size;
        }

        private void flush() throws IOException {
            if (keys.isEmpty()) {
                return;
            }
            Map<String, Object> segment = new LinkedHashMap<>();
            for (int i = 0; i < keys.size(); i++) {
                segment.put(keys.get(i), values.get(i));
            }
            store.put(prefix + count++, codec.encode(segment));
            keys.clear();
            values.clear();
            bytes = 0;
            pause.run();
        }
    }
}
