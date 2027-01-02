package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Buffer for large save transactions that moves to an encrypted temp file above a limit ({@code #2360}). The key
 * exists only in memory and the file is opened with {@code DELETE_ON_CLOSE}.
 */
public final class EncryptedTempSpillBuffer extends OutputStream {

    /** Default limit before spilling. */
    public static final int DEFAULT_THRESHOLD = 16 * 1024 * 1024;

    private static final int CHUNK = 64 * 1024;

    private final Path directory;
    private final int threshold;
    private final byte[] key = new byte[XChaCha20Poly1305.KEY_LENGTH];
    private final List<Integer> sealedLengths = new ArrayList<>();
    private ByteArrayOutputStream memory = new ByteArrayOutputStream();
    private FileChannel file;

    /**
     * Creates a buffer.
     *
     * @param directory where to spill
     * @param threshold bytes kept in memory
     */
    public EncryptedTempSpillBuffer(Path directory, int threshold) {
        this.directory = directory;
        this.threshold = threshold;
        new SecureRandom().nextBytes(key);
    }

    @Override
    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    @Override
    public void write(byte[] buffer, int offset, int length) throws IOException {
        memory.write(buffer, offset, length);
        if (file == null && memory.size() > threshold) {
            Path path = Files.createTempFile(directory, "spill", ".tmp");
            file = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE,
                    StandardOpenOption.DELETE_ON_CLOSE);
        }
        if (file != null && memory.size() >= CHUNK) {
            byte[] pending = memory.toByteArray();
            memory = new ByteArrayOutputStream();
            int at = 0;
            for (; pending.length - at >= CHUNK; at += CHUNK) {
                seal(pending, at, CHUNK);
            }
            memory.write(pending, at, pending.length - at);
        }
    }

    /**
     * Whether data went to disk.
     *
     * @return {@code true} after spilling
     */
    public boolean spilled() {
        return file != null;
    }

    /**
     * Writes the whole content to a stream.
     *
     * @param out receiver
     * @throws IOException on read errors or a manipulated file
     */
    public void writeTo(OutputStream out) throws IOException {
        long position = 0;
        for (int i = 0; i < sealedLengths.size(); i++) {
            ByteBuffer sealed = read(position, sealedLengths.get(i));
            position += sealed.capacity();
            try {
                out.write(XChaCha20Poly1305.decrypt(key, nonce(i), new byte[0], sealed.array()));
            } catch (GeneralSecurityException e) {
                throw new IOException("spill file was changed", e);
            }
        }
        memory.writeTo(out);
    }

    @Override
    public void close() throws IOException {
        Arrays.fill(key, (byte) 0);
        memory = new ByteArrayOutputStream();
        if (file != null) {
            file.close();
        }
    }

    /** Raw file content, for tests. */
    byte[] fileBytes() throws IOException {
        return read(0, Math.toIntExact(file.size())).array();
    }

    private void seal(byte[] data, int offset, int length) throws IOException {
        byte[] sealed = XChaCha20Poly1305.encrypt(key, nonce(sealedLengths.size()), new byte[0],
                Arrays.copyOfRange(data, offset, offset + length));
        ByteBuffer out = ByteBuffer.wrap(sealed);
        long position = file.size();
        while (out.hasRemaining()) {
            position += file.write(out, position);
        }
        sealedLengths.add(sealed.length);
    }

    private ByteBuffer read(long position, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(length);
        while (buffer.hasRemaining()) {
            if (file.read(buffer, position + buffer.position()) < 0) {
                throw new IOException("spill file is truncated");
            }
        }
        return buffer;
    }

    /** The key is used once per buffer, so the chunk number is a unique nonce. */
    private static byte[] nonce(int chunk) {
        return ByteBuffer.allocate(XChaCha20Poly1305.NONCE_LENGTH).putInt(chunk).array();
    }
}
