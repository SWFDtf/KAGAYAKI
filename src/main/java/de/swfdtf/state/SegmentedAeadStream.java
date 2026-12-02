package de.swfdtf.state;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Segmentierte AEAD-Verschlüsselung großer Save-Streams ({@code #2242}, STREAM-Konstruktion).
 *
 * <p>Der Klartext wird in 64-KiB-Chunks zerlegt. Jeder Chunk erhält einen eigenen Schlüssel
 * ({@code HKDF-SHA256(Master, Stream-Salt, "KAGAYAKI/segaead/v1" | Index)}, Rekeying je Chunk) und wird mit
 * ChaCha20-Poly1305 versiegelt; das AAD enthält den fortlaufenden Chunk-Index (64 Bit) und das Last-Chunk-Flag.
 * Vertauschte, fehlende oder abgeschnittene Chunks scheitern daher beim ersten betroffenen Chunk mit
 * {@link StreamTamperException}, bevor dessen Klartext ausgeliefert wird.</p>
 *
 * <p>Format: {@code "KSEG" | Version 1 | 32-Byte-Salt | Chunk*}; jeder Chunk ist {@code Klartextlänge + 16} Bytes,
 * alle außer dem letzten haben exakt 64 KiB Klartext; der letzte darf leer sein.</p>
 */
public final class SegmentedAeadStream {

    /** Klartextgröße eines Chunks. */
    public static final int CHUNK_SIZE = 64 * 1024;

    /** Länge des Poly1305-Tags. */
    public static final int TAG_LENGTH = 16;

    /** Länge des Stream-Headers. */
    public static final int HEADER_LENGTH = 4 + 1 + 32;

    private static final byte[] MAGIC = {'K', 'S', 'E', 'G'};
    private static final byte VERSION = 1;
    private static final byte[] INFO = "KAGAYAKI/segaead/v1".getBytes(StandardCharsets.US_ASCII);
    private static final String TRANSFORMATION = "ChaCha20-Poly1305";

    private SegmentedAeadStream() {
    }

    /**
     * Öffnet einen verschlüsselnden Stream; {@link OutputStream#close()} schreibt den letzten Chunk.
     *
     * @param sink      Ziel (wird beim Schließen mitgeschlossen)
     * @param masterKey 32-Byte-Schlüssel
     * @return verschlüsselnder Stream
     * @throws IOException beim Schreiben des Headers
     */
    public static OutputStream encrypting(OutputStream sink, byte[] masterKey) throws IOException {
        return new EncryptingOutputStream(sink, masterKey, new SecureRandom());
    }

    /**
     * Öffnet einen entschlüsselnden Stream.
     *
     * @param source    Quelle (wird beim Schließen mitgeschlossen)
     * @param masterKey 32-Byte-Schlüssel
     * @return entschlüsselnder Stream; Lesefehler durch Manipulation als {@link StreamTamperException}
     */
    public static InputStream decrypting(InputStream source, byte[] masterKey) {
        return new DecryptingInputStream(source, masterKey);
    }

    private static byte[] aad(long index, boolean last) {
        return ByteBuffer.allocate(9).putLong(index).put((byte) (last ? 1 : 0)).array();
    }

    private static Cipher chunkCipher(int mode, byte[] prk, long index) throws GeneralSecurityException {
        byte[] info = ByteBuffer.allocate(INFO.length + 8).put(INFO).putLong(index).array();
        byte[] chunkKey = Hkdf.expand(prk, info, 32);
        byte[] nonce = ByteBuffer.allocate(12).putInt(0).putLong(index).array();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, new SecretKeySpec(chunkKey, "ChaCha20"), new IvParameterSpec(nonce));
        Arrays.fill(chunkKey, (byte) 0);
        return cipher;
    }

    private static byte[] requireKey(byte[] masterKey) {
        if (masterKey.length != 32) {
            throw new IllegalArgumentException("master key must be 32 bytes");
        }
        return masterKey;
    }

    /** Verschlüsselnde Seite. */
    private static final class EncryptingOutputStream extends OutputStream {

        private final OutputStream sink;
        private final byte[] prk;
        private final byte[] buffer = new byte[CHUNK_SIZE];
        private int buffered;
        private long index;
        private boolean closed;

        EncryptingOutputStream(OutputStream sink, byte[] masterKey, SecureRandom random) throws IOException {
            this.sink = sink;
            byte[] salt = new byte[32];
            random.nextBytes(salt);
            this.prk = Hkdf.extract(salt, requireKey(masterKey));
            sink.write(MAGIC);
            sink.write(VERSION);
            sink.write(salt);
        }

        @Override
        public void write(int b) throws IOException {
            write(new byte[] {(byte) b}, 0, 1);
        }

        @Override
        public void write(byte[] data, int offset, int length) throws IOException {
            if (closed) {
                throw new IOException("stream closed");
            }
            int pos = offset;
            int remaining = length;
            while (remaining > 0) {
                if (buffered == CHUNK_SIZE) {
                    emit(false);
                }
                int take = Math.min(CHUNK_SIZE - buffered, remaining);
                System.arraycopy(data, pos, buffer, buffered, take);
                buffered += take;
                pos += take;
                remaining -= take;
            }
        }

        private void emit(boolean last) throws IOException {
            try {
                Cipher cipher = chunkCipher(Cipher.ENCRYPT_MODE, prk, index);
                cipher.updateAAD(aad(index, last));
                sink.write(cipher.doFinal(buffer, 0, buffered));
            } catch (GeneralSecurityException e) {
                throw new IOException("chunk encryption failed", e);
            }
            index++;
            buffered = 0;
        }

        @Override
        public void flush() throws IOException {
            sink.flush();
        }

        @Override
        public void close() throws IOException {
            if (closed) {
                return;
            }
            closed = true;
            try {
                emit(true);
                sink.flush();
            } finally {
                Arrays.fill(prk, (byte) 0);
                Arrays.fill(buffer, (byte) 0);
                sink.close();
            }
        }
    }

    /** Entschlüsselnde Seite. */
    private static final class DecryptingInputStream extends InputStream {

        private final PushbackInputStream source;
        private final byte[] masterKey;
        private final byte[] cipherChunk = new byte[CHUNK_SIZE + TAG_LENGTH];
        private byte[] prk;
        private byte[] plain = new byte[0];
        private int plainPos;
        private long index;
        private boolean finished;

        DecryptingInputStream(InputStream source, byte[] masterKey) {
            this.source = new PushbackInputStream(source, 1);
            this.masterKey = requireKey(masterKey).clone();
        }

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            int n = read(one, 0, 1);
            return n < 0 ? -1 : one[0] & 0xFF;
        }

        @Override
        public int read(byte[] dst, int offset, int length) throws IOException {
            if (length == 0) {
                return 0;
            }
            while (plainPos == plain.length) {
                if (!nextChunk()) {
                    return -1;
                }
            }
            int n = Math.min(length, plain.length - plainPos);
            System.arraycopy(plain, plainPos, dst, offset, n);
            plainPos += n;
            return n;
        }

        private boolean nextChunk() throws IOException {
            if (finished) {
                return false;
            }
            if (prk == null) {
                byte[] header = source.readNBytes(HEADER_LENGTH);
                if (header.length != HEADER_LENGTH || !Arrays.equals(Arrays.copyOf(header, 4), MAGIC)
                        || header[4] != VERSION) {
                    throw new StreamTamperException("missing or corrupt stream header", -1);
                }
                prk = Hkdf.extract(Arrays.copyOfRange(header, 5, HEADER_LENGTH), masterKey);
            }
            int n = source.readNBytes(cipherChunk, 0, cipherChunk.length);
            if (n < TAG_LENGTH) {
                throw new StreamTamperException("stream truncated before final chunk " + index, index);
            }
            boolean last;
            if (n < cipherChunk.length) {
                last = true;
            } else {
                int peek = source.read();
                last = peek < 0;
                if (!last) {
                    source.unread(peek);
                }
            }
            try {
                Cipher cipher = chunkCipher(Cipher.DECRYPT_MODE, prk, index);
                cipher.updateAAD(aad(index, last));
                plain = cipher.doFinal(cipherChunk, 0, n);
            } catch (AEADBadTagException e) {
                throw new StreamTamperException("authentication failed at chunk " + index
                        + (last ? " (unexpected end of stream)" : ""), index);
            } catch (GeneralSecurityException e) {
                throw new IOException("chunk decryption failed", e);
            }
            plainPos = 0;
            index++;
            finished = last;
            return true;
        }

        @Override
        public void close() throws IOException {
            if (prk != null) {
                Arrays.fill(prk, (byte) 0);
            }
            Arrays.fill(masterKey, (byte) 0);
            source.close();
        }
    }
}
