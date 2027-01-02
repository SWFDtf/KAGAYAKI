package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Save file made of typed segments with a directory at a fixed place at the end ({@code #2305}). Each segment has its
 * own SHA-256, so it can be verified alone, and damage to an optional segment does not cost the save
 * ({@code #2308}).
 */
public final class SegmentDirectoryContainer {

    private static final int MAGIC = 0x4B534447;
    private static final int ENTRY = 4 + 4 + 4 + 32;
    private static final int TRAILER = 4 + 4;

    /** 1×1 grey PNG shown instead of a damaged thumbnail. */
    private static final byte[] PLACEHOLDER_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAAAAAA6fptVAAAACklEQVR4nGNoAAAAggCBd81ytgAAAABJRU5ErkJggg==");

    private record Entry(int offset, int length, byte[] hash) {
    }

    private final byte[] data;
    private final Map<String, Entry> directory;

    private SegmentDirectoryContainer(byte[] data, Map<String, Entry> directory) {
        this.data = data;
        this.directory = directory;
    }

    /**
     * Builds a file.
     *
     * @param segments four-letter type to payload, for example {@code STAT}
     * @return file bytes: payloads, directory, entry count, magic
     */
    public static byte[] write(Map<String, byte[]> segments) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        ByteArrayOutputStream footer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(footer)) {
            for (Map.Entry<String, byte[]> segment : segments.entrySet()) {
                byte[] type = segment.getKey().getBytes(StandardCharsets.US_ASCII);
                if (type.length != 4 || !segment.getKey().chars().allMatch(c -> c >= 32 && c < 127)) {
                    throw new IllegalArgumentException("segment type needs four letters: " + segment.getKey());
                }
                out.write(type);
                out.writeInt(body.size());
                out.writeInt(segment.getValue().length);
                out.write(sha256(segment.getValue(), 0, segment.getValue().length));
                body.writeBytes(segment.getValue());
            }
            out.writeInt(segments.size());
            out.writeInt(MAGIC);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        body.writeBytes(footer.toByteArray());
        return body.toByteArray();
    }

    /**
     * Reads the directory without touching the payloads.
     *
     * @param data file bytes
     * @return container
     * @throws IllegalArgumentException if the directory is missing or inconsistent
     */
    public static SegmentDirectoryContainer open(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        if (data.length < TRAILER || in.getInt(data.length - 4) != MAGIC) {
            throw new IllegalArgumentException("not a segmented save");
        }
        int count = in.getInt(data.length - TRAILER);
        if (count < 0 || count > (data.length - TRAILER) / ENTRY) {
            throw new IllegalArgumentException("corrupt segment directory");
        }
        int start = data.length - TRAILER - count * ENTRY;
        Map<String, Entry> directory = new LinkedHashMap<>();
        in.position(start);
        for (int i = 0; i < count; i++) {
            byte[] type = new byte[4];
            in.get(type);
            int offset = in.getInt();
            int length = in.getInt();
            byte[] hash = new byte[32];
            in.get(hash);
            if (offset < 0 || length < 0 || offset > start - length) {
                throw new IllegalArgumentException("segment outside the file");
            }
            directory.put(new String(type, StandardCharsets.US_ASCII), new Entry(offset, length, hash));
        }
        return new SegmentDirectoryContainer(data, directory);
    }

    /**
     * Reads one verified segment.
     *
     * @param type four-letter type
     * @return payload, empty if the segment is missing or damaged
     */
    public Optional<byte[]> segment(String type) {
        Entry entry = directory.get(type);
        if (entry == null
                || !MessageDigest.isEqual(entry.hash(), sha256(data, entry.offset(), entry.length()))) {
            return Optional.empty();
        }
        return Optional.of(Arrays.copyOfRange(data, entry.offset(), entry.offset() + entry.length()));
    }

    /**
     * The thumbnail for the save list ({@code #2308}).
     *
     * @return {@code THMB} segment, or a grey placeholder image if it is missing or damaged
     */
    public byte[] thumbnail() {
        return segment("THMB").orElseGet(PLACEHOLDER_PNG::clone);
    }

    /**
     * Reads a segment the game cannot do without.
     *
     * @param type four-letter type
     * @return payload
     * @throws IllegalStateException if it is missing or damaged
     */
    public byte[] require(String type) {
        return segment(type).orElseThrow(() -> new IllegalStateException("segment " + type + " is damaged"));
    }

    private static byte[] sha256(byte[] bytes, int offset, int length) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(bytes, offset, length);
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
