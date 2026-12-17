package de.swfdtf.tools;

import de.swfdtf.core.PackageSignatureVerifier;
import de.swfdtf.core.VfsSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lesezugriff auf {@code .vpak}-Container im Format v3 ({@code #2824}); Format siehe {@link VpakV3Writer}.
 *
 * <p>Einträge werden nie komplett dekomprimiert, um einen Ausschnitt zu lesen: {@link #openSeekable(String)} liefert
 * einen {@link VpakSeekableChannel}, der über die Seek-Table nur die betroffenen Frames liest. Archive im Format
 * v1/v2 liest weiterhin {@link VpakArchiver}; {@link #isV3(Path)} unterscheidet die Formate.</p>
 */
public final class VpakV3Archive implements VfsSource, AutoCloseable {

    private final Path file;
    private final FileChannel channel;
    private final Map<String, VpakV3Writer.EntryInfo> entries;
    private final Map<Integer, VpakFrameCodec> codecs;

    private VpakV3Archive(Path file, FileChannel channel, Map<String, VpakV3Writer.EntryInfo> entries,
                          Map<Integer, VpakFrameCodec> codecs) {
        this.file = file;
        this.channel = channel;
        this.entries = entries;
        this.codecs = codecs;
    }

    /**
     * Öffnet ein v3-Archiv mit den Referenz-Codecs ({@link ZstdFrameCodec}, {@link DeflateFrameCodec}).
     *
     * @param file Archivdatei
     * @return geöffnetes Archiv
     * @throws IOException wenn Kopf oder Inhaltsverzeichnis ungültig sind
     */
    public static VpakV3Archive open(Path file) throws IOException {
        return open(file, List.of());
    }

    /**
     * Öffnet ein v3-Archiv; zusätzliche Codecs ersetzen Referenz-Codecs gleicher Kennung (z. B. nativer Zstd).
     *
     * @param file        Archivdatei
     * @param extraCodecs zusätzliche oder ersetzende Codecs
     * @return geöffnetes Archiv
     * @throws IOException wenn Kopf oder Inhaltsverzeichnis ungültig sind
     */
    public static VpakV3Archive open(Path file, List<VpakFrameCodec> extraCodecs) throws IOException {
        Map<Integer, VpakFrameCodec> codecs = new LinkedHashMap<>();
        codecs.put(ZstdFrameCodec.ID, new ZstdFrameCodec());
        codecs.put(DeflateFrameCodec.ID, new DeflateFrameCodec());
        for (VpakFrameCodec codec : extraCodecs) {
            codecs.put(codec.id(), codec);
        }
        FileChannel raw = FileChannel.open(file, StandardOpenOption.READ);
        FileChannel channel = raw;
        try {
            // #2829: versiegelte Archive (Version 4) lesen über eine blockweise prüfende Sicht.
            channel = VpakMerkle.unwrap(channel, null);
            long size = channel.size();
            ByteBuffer header = readAt(channel, 0, VpakV3Writer.HEADER_SIZE).order(ByteOrder.BIG_ENDIAN);
            byte[] magic = new byte[4];
            header.get(magic);
            if (!VpakArchiver.MAGIC.equals(new String(magic, StandardCharsets.US_ASCII))) {
                throw new IOException("Keine VPAK-Datei: " + file);
            }
            int version = header.getInt();
            if (version != VpakV3Writer.FORMAT_VERSION) {
                throw new IOException("Keine VPAK-v3-Datei (Version " + version + "): " + file);
            }
            int count = header.getInt();
            long tocOffset = header.getLong();
            if (count < 0 || tocOffset < VpakV3Writer.HEADER_SIZE || tocOffset > size) {
                throw new IOException("Beschädigter VPAK-v3-Kopf: " + file);
            }
            ByteBuffer toc = readAt(channel, tocOffset, Math.toIntExact(size - tocOffset))
                    .order(ByteOrder.BIG_ENDIAN);
            Map<String, VpakV3Writer.EntryInfo> entries = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                byte[] name = new byte[toc.getShort() & 0xFFFF];
                toc.get(name);
                VpakV3Writer.EntryInfo info = new VpakV3Writer.EntryInfo(new String(name, StandardCharsets.UTF_8),
                        toc.get() & 0xFF, toc.getInt(), toc.getLong(), toc.getLong(), toc.getLong());
                if (info.dataOffset() < VpakV3Writer.HEADER_SIZE
                        || info.dataOffset() + info.storedSize() > tocOffset) {
                    throw new IOException("Eintrag außerhalb des Datenbereichs: " + info.path());
                }
                entries.put(info.path(), info);
            }
            VpakV3Archive archive = new VpakV3Archive(file, channel, entries, codecs);
            ZstdAssetDictionaries.register(archive, codecs);
            return archive;
        } catch (IOException | RuntimeException ex) {
            raw.close();
            throw ex instanceof IOException io ? io : new IOException("Beschädigtes VPAK-v3-Archiv: " + file, ex);
        }
    }

    /** @return Anzahl geprüfter 64-KiB-Blöcke ({@code #2829}), {@code -1} bei unversiegelten Archiven */
    long blocksVerified() {
        return channel instanceof VpakMerkle.VerifiedChannel v ? v.blocksVerified() : -1;
    }

    /**
     * Prüft die abgetrennte Ed25519-Signatur ({@code <archiv>.sig}) und öffnet das Archiv erst danach
     * ({@code #3225}).
     *
     * @param file     Archivdatei
     * @param verifier Signaturprüfer
     * @return geöffnetes Archiv
     * @throws IOException       wenn Kopf oder Inhaltsverzeichnis ungültig sind
     * @throws SecurityException wenn die Signatur fehlt oder das Archiv manipuliert ist
     */
    public static VpakV3Archive openVerified(Path file, PackageSignatureVerifier verifier) throws IOException {
        verifier.verifyFile(file);
        return open(file);
    }

    /**
     * Prüft, ob eine Datei ein {@code .vpak} im Format v3 ist.
     *
     * @param file Datei
     * @return {@code true} bei Magic {@code VPAK} und Version 3
     * @throws IOException wenn die Datei nicht gelesen werden kann
     */
    public static boolean isV3(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            if (channel.size() < VpakV3Writer.HEADER_SIZE) {
                return false;
            }
            ByteBuffer header = readAt(channel, 0, 8).order(ByteOrder.BIG_ENDIAN);
            byte[] magic = new byte[4];
            header.get(magic);
            return VpakArchiver.MAGIC.equals(new String(magic, StandardCharsets.US_ASCII))
                    && header.getInt() == VpakV3Writer.FORMAT_VERSION;
        }
    }

    /**
     * Liefert alle Einträge in Archivreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<VpakV3Writer.EntryInfo> entries() {
        return List.copyOf(entries.values());
    }

    /**
     * Öffnet einen Eintrag für wahlfreien Zugriff.
     *
     * @param path Archivpfad
     * @return Kanal über den Klartext des Eintrags (lädt nur die Seek-Table)
     * @throws IOException wenn der Eintrag fehlt, der Codec unbekannt oder die Seek-Table beschädigt ist
     */
    public VpakSeekableChannel openSeekable(String path) throws IOException {
        VpakV3Writer.EntryInfo info = entries.get(path);
        if (info == null) {
            throw new java.nio.file.NoSuchFileException(path);
        }
        VpakFrameCodec codec = codecs.get(info.codecId());
        if (codec == null) {
            throw new IOException("Kein Codec für ID " + info.codecId() + " registriert (" + path + ")");
        }
        return new VpakSeekableChannel(channel, info, codec);
    }

    @Override
    public String describe() {
        return "vpak3:" + file;
    }

    @Override
    public boolean exists(String path) {
        return entries.containsKey(path);
    }

    @Override
    public byte[] read(String path) throws IOException {
        try (VpakSeekableChannel seekable = openSeekable(path)) {
            return seekable.read(0, Math.toIntExact(seekable.size()));
        }
    }

    @Override
    public List<String> list(String directory) {
        String prefix = directory.isEmpty() ? "" : directory + "/";
        return entries.keySet().stream().filter(p -> p.startsWith(prefix)).sorted().toList();
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }

    static ByteBuffer readAt(FileChannel channel, long position, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(length);
        long pos = position;
        while (buffer.hasRemaining()) {
            int n = channel.read(buffer, pos);
            if (n < 0) {
                throw new java.io.EOFException("Unerwartetes Dateiende bei " + pos);
            }
            pos += n;
        }
        return buffer.flip();
    }
}
