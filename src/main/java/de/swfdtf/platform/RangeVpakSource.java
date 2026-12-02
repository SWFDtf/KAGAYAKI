package de.swfdtf.platform;

import de.swfdtf.core.VfsSource;
import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Schreibgeschützte {@link VfsSource} über ein entferntes {@code .vpak}-Archiv ({@code #5439}).
 *
 * <p>Beim Öffnen werden nur der 20-Byte-Header und das Inhaltsverzeichnis (Ende der Datei) per
 * {@code Range}-Request geladen; Einträge werden erst beim {@link #read(String)} gezielt nachgeladen, entpackt
 * und per CRC32 geprüft. Das Archiv wird nie vollständig übertragen. Verschlüsselte Archive (Format 2) werden
 * nicht unterstützt. {@link #bytesTransferred()} und {@link #requestCount()} zählen die übertragenen
 * Nutzbytes. Thread-sicher.</p>
 */
public final class RangeVpakSource implements VfsSource {

    private static final int HEADER_SIZE = 20;
    private static final int FORMAT_VERSION = 1;
    private static final byte[] MAGIC = "VPAK".getBytes(StandardCharsets.US_ASCII);

    private record Entry(long offset, long uncompressedSize, long compressedSize, long crc32) {
    }

    private final URI uri;
    private final RangeFetcher fetcher;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final AtomicLong transferred = new AtomicLong();
    private final AtomicLong requests = new AtomicLong();

    /**
     * Öffnet das entfernte Archiv (lädt Header und Inhaltsverzeichnis).
     *
     * @param uri     URI der {@code .vpak}-Datei
     * @param fetcher Transport
     * @throws IOException bei Netzwerkfehlern oder ungültigem Archiv
     */
    public RangeVpakSource(URI uri, RangeFetcher fetcher) throws IOException {
        this.uri = uri;
        this.fetcher = fetcher;
        RangeFetcher.Part head = fetch(0, HEADER_SIZE);
        ByteBuffer header = ByteBuffer.wrap(head.data()).order(ByteOrder.BIG_ENDIAN);
        if (head.data().length < HEADER_SIZE) {
            throw new IOException("VPAK zu klein: " + uri);
        }
        for (byte expected : MAGIC) {
            if (header.get() != expected) {
                throw new IOException("Ungültiger VPAK-Magic: " + uri);
            }
        }
        int version = header.getInt();
        if (version != FORMAT_VERSION) {
            throw new IOException("Nicht unterstütztes VPAK-Format über Range: " + version);
        }
        int count = header.getInt();
        long tocOffset = header.getLong();
        long total = head.totalLength();
        if (count < 0 || tocOffset < HEADER_SIZE || tocOffset > total || total - tocOffset > Integer.MAX_VALUE) {
            throw new IOException("Beschädigte VPAK-Kopfdaten: " + uri);
        }
        if (count > 0) {
            parseToc(fetch(tocOffset, total - tocOffset).data(), count, tocOffset);
        }
    }

    private void parseToc(byte[] raw, int count, long tocOffset) throws IOException {
        ByteBuffer toc = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN);
        for (int i = 0; i < count; i++) {
            if (toc.remaining() < 4) {
                throw new IOException("Abgeschnittenes Inhaltsverzeichnis bei Eintrag " + i);
            }
            int len = toc.getInt();
            if (len <= 0 || len > 4096 || toc.remaining() < len + 32) {
                throw new IOException("Ungültiger Eintrag " + i + " im Inhaltsverzeichnis");
            }
            byte[] name = new byte[len];
            toc.get(name);
            String path = VirtualFileSystem.normalizePath(new String(name, StandardCharsets.UTF_8));
            Entry entry = new Entry(toc.getLong(), toc.getLong(), toc.getLong(), toc.getLong());
            if (entry.offset() < HEADER_SIZE || entry.compressedSize() < 0 || entry.uncompressedSize() < 0
                    || entry.compressedSize() > tocOffset - entry.offset()
                    || entry.uncompressedSize() > Integer.MAX_VALUE) {
                throw new IOException("Beschädigte Offsets für Eintrag '" + path + "'");
            }
            entries.put(path, entry);
        }
    }

    private RangeFetcher.Part fetch(long offset, long length) throws IOException {
        RangeFetcher.Part part = fetcher.fetch(uri, offset, length);
        transferred.addAndGet(part.data().length);
        requests.incrementAndGet();
        return part;
    }

    /**
     * Bisher übertragene Nutzbytes (Header, Verzeichnis und gelesene Einträge).
     *
     * @return Bytes
     */
    public long bytesTransferred() {
        return transferred.get();
    }

    /**
     * Anzahl bisher gestellter Range-Requests.
     *
     * @return Requests
     */
    public long requestCount() {
        return requests.get();
    }

    @Override
    public String describe() {
        return "vpak-range:" + uri;
    }

    @Override
    public boolean exists(String path) {
        return entries.containsKey(VirtualFileSystem.normalizePath(path));
    }

    @Override
    public byte[] read(String path) throws IOException {
        String normalized = VirtualFileSystem.normalizePath(path);
        Entry entry = entries.get(normalized);
        if (entry == null) {
            throw new NoSuchFileException(describe() + "/" + normalized);
        }
        byte[] compressed = entry.compressedSize() == 0 ? new byte[0]
                : fetch(entry.offset(), entry.compressedSize()).data();
        byte[] data = inflate(compressed, (int) entry.uncompressedSize(), normalized);
        CRC32 crc = new CRC32();
        crc.update(data);
        if (crc.getValue() != entry.crc32()) {
            throw new IOException("CRC32-Fehler für Eintrag '" + normalized + "'");
        }
        return data;
    }

    @Override
    public List<String> list(String directory) {
        String prefix = directory.isEmpty() ? "" : directory + "/";
        return entries.keySet().stream().filter(k -> k.startsWith(prefix)).sorted().toList();
    }

    private static byte[] inflate(byte[] compressed, int expected, String path) throws IOException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            byte[] out = new byte[expected];
            int filled = 0;
            while (filled < expected && !inflater.finished()) {
                int n = inflater.inflate(out, filled, expected - filled);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                filled += n;
            }
            if (filled != expected) {
                throw new IOException("Unvollständig entpackter Eintrag '" + path + "'");
            }
            return out;
        } catch (DataFormatException ex) {
            throw new IOException("Beschädigter Eintrag '" + path + "'", ex);
        } finally {
            inflater.end();
        }
    }
}
