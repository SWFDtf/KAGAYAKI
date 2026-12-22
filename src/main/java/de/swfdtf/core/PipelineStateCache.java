package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.zip.CRC32;

/**
 * Persistenter Pipeline-Zustands-Cache je Gerät ({@code #5516}, API-neutraler Anteil): merkt sich die verwendeten
 * Pipeline-Beschreibungen, damit ein späterer Start sie beim Laden vorwärmt statt beim ersten Effektaufruf.
 *
 * <p>Die Datei liegt je Geräteschlüssel (SHA-256 der Gerätekennung) im Cache-Verzeichnis; beschädigte oder fremde
 * Dateien werden verworfen. Den binären {@code VkPipelineCache} speichert
 * {@code de.swfdtf.graphics.PipelineCacheStore}. Nicht thread-sicher.</p>
 */
public final class PipelineStateCache {

    private static final int MAGIC = 0x4B505343;

    /**
     * Beschreibung einer Pipeline.
     *
     * @param id     eindeutiger Name
     * @param stages Shader-Quellen oder Zustände je Stufen-Name (z. B. {@code vertex}, {@code fragment},
     *               {@code blend})
     */
    public record Description(String id, Map<String, String> stages) {
        /**
         * Kopiert die Stufen unveränderlich.
         *
         * @param id     Name
         * @param stages Stufen
         */
        public Description {
            Objects.requireNonNull(id, "id");
            stages = Map.copyOf(stages);
        }
    }

    private final Path file;
    private final Map<String, Description> descriptions = new LinkedHashMap<>();

    private PipelineStateCache(Path file) {
        this.file = file;
    }

    /**
     * Öffnet den Cache eines Geräts.
     *
     * @param directory Cache-Verzeichnis
     * @param deviceId  Gerätekennung samt Treiberversion
     * @return Cache, leer bei fehlender oder beschädigter Datei
     */
    public static PipelineStateCache open(Path directory, String deviceId) {
        try {
            String key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(deviceId.getBytes(StandardCharsets.UTF_8)), 0, 16);
            PipelineStateCache cache = new PipelineStateCache(directory.resolve("pipelines-" + key + ".kpsc"));
            cache.load();
            return cache;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Merkt eine Beschreibung (gleiche ID ersetzt).
     *
     * @param description Beschreibung
     */
    public void record(Description description) {
        descriptions.put(description.id(), description);
    }

    /**
     * Alle Beschreibungen in Aufzeichnungsreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Description> descriptions() {
        return List.copyOf(descriptions.values());
    }

    /**
     * Übergibt jede Beschreibung dem Erzeuger; aufzurufen während des Ladens.
     *
     * @param factory erzeugt und wärmt die Pipeline; wirft er, wird der Eintrag verworfen
     * @return Anzahl erfolgreich vorgewärmter Pipelines
     */
    public int prewarm(Consumer<Description> factory) {
        int warmed = 0;
        for (Description description : descriptions()) {
            try {
                factory.accept(description);
                warmed++;
            } catch (RuntimeException e) {
                // Veralteter Eintrag (z. B. geänderter Shader): beim nächsten Speichern entfernt.
                descriptions.remove(description.id());
            }
        }
        return warmed;
    }

    /**
     * Schreibt den Cache atomar.
     *
     * @throws UncheckedIOException bei Schreibfehlern
     */
    public void save() {
        try {
            ByteArrayOutputStream payload = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(payload);
            out.writeInt(descriptions.size());
            for (Description description : descriptions.values()) {
                write(out, description.id());
                out.writeInt(description.stages().size());
                for (Map.Entry<String, String> stage : description.stages().entrySet()) {
                    write(out, stage.getKey());
                    write(out, stage.getValue());
                }
            }
            byte[] data = payload.toByteArray();
            CRC32 crc = new CRC32();
            crc.update(data);
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            DataOutputStream header = new DataOutputStream(all);
            header.writeInt(MAGIC);
            header.writeLong(crc.getValue());
            header.write(data);
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temporary, all.toByteArray());
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            byte[] raw = Files.readAllBytes(file);
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            if (in.readInt() != MAGIC) {
                return;
            }
            long expected = in.readLong();
            CRC32 crc = new CRC32();
            crc.update(raw, Integer.BYTES + Long.BYTES, raw.length - Integer.BYTES - Long.BYTES);
            if (crc.getValue() != expected) {
                return;
            }
            for (int count = in.readInt(); count > 0; count--) {
                String id = read(in);
                Map<String, String> stages = new LinkedHashMap<>();
                for (int s = in.readInt(); s > 0; s--) {
                    stages.put(read(in), read(in));
                }
                record(new Description(id, stages));
            }
        } catch (IOException e) {
            descriptions.clear();
        }
    }

    private static void write(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String read(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > in.available()) {
            throw new IOException("Ungültige Länge: " + length);
        }
        return new String(in.readNBytes(length), StandardCharsets.UTF_8);
    }
}
