package de.swfdtf.graphics;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Persistenter Pipeline-Cache auf Disk ({@code #4628}): serialisiert den {@code VkPipelineCache} eines
 * {@link PipelineBackend} pro GPU-UUID und Treiberversion nach {@code .kagcache/pipelines.bin} und verwirft ihn bei
 * Header-Mismatch (andere GPU, anderer Treiber, anderes Format, abgeschnittene oder beschädigte Datei).
 *
 * <p>Dateiformat (Big-Endian): Magic {@code KAGP}, Format-Version ({@code int}), GPU-UUID (16 Byte), Länge und
 * UTF-8-Text der Treiberversion, Länge der Nutzdaten ({@code int}), CRC-32 der Nutzdaten, Nutzdaten.
 * Geschrieben wird atomar über eine temporäre Datei.</p>
 */
public final class PipelineCacheStore {

    /** Verzeichnisname unterhalb des Projekt-Wurzelverzeichnisses. */
    public static final String DIRECTORY = ".kagcache";

    /** Dateiname des Pipeline-Caches. */
    public static final String FILE = "pipelines.bin";

    private static final int MAGIC = 0x4B414750;
    private static final int FORMAT = 1;
    private static final int UUID_BYTES = 16;

    /** Ergebnis eines Ladeversuchs. */
    public enum Status {
        /** Cache passt zu GPU und Treiber und wurde geladen. */
        LOADED,
        /** Es gibt noch keine Cache-Datei. */
        MISSING,
        /** Datei gehört zu einer anderen GPU und wurde gelöscht. */
        DISCARDED_GPU_MISMATCH,
        /** Datei gehört zu einer anderen Treiberversion und wurde gelöscht. */
        DISCARDED_DRIVER_MISMATCH,
        /** Magic, Format-Version, Länge oder Prüfsumme stimmen nicht; Datei wurde gelöscht. */
        DISCARDED_CORRUPT
    }

    /**
     * Ergebnis von {@link #load}.
     *
     * @param status Ausgang
     * @param data   Nutzdaten bei {@link Status#LOADED}, sonst leer
     */
    public record LoadResult(Status status, byte[] data) {
    }

    private final Path file;

    /**
     * Erzeugt den Store.
     *
     * @param root Wurzelverzeichnis (die Datei liegt unter {@code root/.kagcache/pipelines.bin})
     */
    public PipelineCacheStore(Path root) {
        this.file = Objects.requireNonNull(root, "root").resolve(DIRECTORY).resolve(FILE);
    }

    /**
     * Pfad der Cache-Datei.
     *
     * @return Pfad
     */
    public Path file() {
        return file;
    }

    /**
     * Lädt den Cache, sofern Header zu GPU und Treiber passen; andernfalls wird die Datei gelöscht.
     *
     * @param gpuUuid       UUID der aktuellen GPU (32 Hex-Zeichen)
     * @param driverVersion aktuelle Treiberversion
     * @return Status und ggf. Nutzdaten
     */
    public LoadResult load(String gpuUuid, String driverVersion) {
        byte[] expectedUuid = uuidBytes(gpuUuid);
        byte[] raw;
        try {
            if (!Files.isRegularFile(file)) {
                return new LoadResult(Status.MISSING, new byte[0]);
            }
            raw = Files.readAllBytes(file);
        } catch (IOException e) {
            return discard(Status.DISCARDED_CORRUPT);
        }
        try {
            ByteBuffer in = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN);
            if (in.getInt() != MAGIC || in.getInt() != FORMAT) {
                return discard(Status.DISCARDED_CORRUPT);
            }
            byte[] uuid = new byte[UUID_BYTES];
            in.get(uuid);
            byte[] version = new byte[in.getInt()];
            in.get(version);
            int length = in.getInt();
            long crc = in.getInt() & 0xFFFFFFFFL;
            if (length < 0 || length != in.remaining()) {
                return discard(Status.DISCARDED_CORRUPT);
            }
            byte[] payload = new byte[length];
            in.get(payload);
            CRC32 check = new CRC32();
            check.update(payload);
            if (check.getValue() != crc) {
                return discard(Status.DISCARDED_CORRUPT);
            }
            if (!Arrays.equals(uuid, expectedUuid)) {
                return discard(Status.DISCARDED_GPU_MISMATCH);
            }
            if (!new String(version, StandardCharsets.UTF_8).equals(driverVersion)) {
                return discard(Status.DISCARDED_DRIVER_MISMATCH);
            }
            return new LoadResult(Status.LOADED, payload);
        } catch (RuntimeException e) {
            return discard(Status.DISCARDED_CORRUPT);
        }
    }

    /**
     * Schreibt den Cache atomar.
     *
     * @param gpuUuid       UUID der GPU (32 Hex-Zeichen)
     * @param driverVersion Treiberversion
     * @param data          Cache-Nutzdaten
     * @throws IOException bei Schreibfehlern
     */
    public void save(String gpuUuid, String driverVersion, byte[] data) throws IOException {
        byte[] version = driverVersion.getBytes(StandardCharsets.UTF_8);
        CRC32 crc = new CRC32();
        crc.update(data);
        ByteBuffer out = ByteBuffer.allocate(4 + 4 + UUID_BYTES + 4 + version.length + 4 + 4 + data.length)
                .order(ByteOrder.BIG_ENDIAN);
        out.putInt(MAGIC).putInt(FORMAT).put(uuidBytes(gpuUuid)).putInt(version.length).put(version)
                .putInt(data.length).putInt((int) crc.getValue()).put(data);
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(FILE + ".tmp");
        Files.write(tmp, out.array());
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Initialisiert ein Backend mit dem passenden gespeicherten Cache (Kaltstart).
     *
     * @param backend Backend
     * @return Ladeergebnis
     */
    public LoadResult restore(PipelineBackend backend) {
        LoadResult result = load(backend.gpuUuid(), backend.driverVersion());
        if (result.status() == Status.LOADED) {
            backend.loadCache(result.data());
        }
        return result;
    }

    /**
     * Speichert den Cache eines Backends.
     *
     * @param backend Backend
     * @throws IOException bei Schreibfehlern
     */
    public void persist(PipelineBackend backend) throws IOException {
        save(backend.gpuUuid(), backend.driverVersion(), backend.cacheData());
    }

    private LoadResult discard(Status status) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Beim nächsten save() wird die Datei ohnehin überschrieben.
        }
        return new LoadResult(status, new byte[0]);
    }

    private static byte[] uuidBytes(String hex) {
        if (hex.length() != UUID_BYTES * 2) {
            throw new IllegalArgumentException("GPU-UUID braucht 32 Hex-Zeichen: " + hex);
        }
        byte[] out = new byte[UUID_BYTES];
        for (int i = 0; i < UUID_BYTES; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
