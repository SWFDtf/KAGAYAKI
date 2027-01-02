package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32C;
import javax.crypto.AEADBadTagException;

/**
 * Encrypted save with a readable, authenticated metadata preamble ({@code #2283}) and precise failure codes
 * ({@code #2284}).
 *
 * <p>Layout: magic, key id, length of the {@link CrossSaveCipher} envelope, CRC32C of these twelve bytes, then
 * the envelope. The metadata is the envelope header: readable without key, covered by the AEAD tag.</p>
 */
public final class SealedSaveEnvelope {

    /** Why a save could not be opened. */
    public enum Failure {
        /** Preamble damaged or foreign. */
        HEADER_CORRUPT,
        /** Content or metadata changed. */
        AEAD_TAG_MISMATCH,
        /** File ends early. */
        TRUNCATED_STREAM,
        /** Sealed with another key. */
        WRONG_KEY_ID
    }

    /** Failure with its code. */
    public static final class OpenException extends Exception {

        private static final long serialVersionUID = 1L;

        /** Why opening failed. */
        private final Failure failure;

        OpenException(Failure failure) {
            super(failure.name());
            this.failure = failure;
        }

        /**
         * The code.
         *
         * @return failure
         */
        public Failure failure() {
            return failure;
        }
    }

    private static final int MAGIC = 0x4B534531;
    private static final int PREAMBLE = 16;
    private static final int BLOB_HEADER = 8;
    private static final byte[] SALT = "KAGAYAKI/sealed-save".getBytes(StandardCharsets.US_ASCII);

    private SealedSaveEnvelope() {
    }

    /**
     * Encrypts a save.
     *
     * @param keyId    id of the key
     * @param key      secret
     * @param metadata readable metadata
     * @param payload  secret content
     * @return file bytes
     */
    public static byte[] seal(int keyId, byte[] key, byte[] metadata, byte[] payload) {
        byte[] blob = cipher(keyId, key).seal(metadata, payload);
        ByteBuffer out = ByteBuffer.allocate(PREAMBLE + blob.length).putInt(MAGIC).putInt(keyId).putInt(blob.length);
        return out.putInt(crc(out.array())).put(blob).array();
    }

    /**
     * Reads the metadata without a key. It is only trustworthy after {@link #open}.
     *
     * @param file file bytes
     * @return metadata
     * @throws OpenException if the preamble or length is damaged
     */
    public static byte[] peekMetadata(byte[] file) throws OpenException {
        checkStructure(file);
        int length = ByteBuffer.wrap(file).getInt(PREAMBLE + 4);
        if (length < 0 || length > file.length - PREAMBLE - BLOB_HEADER) {
            throw new OpenException(Failure.HEADER_CORRUPT);
        }
        return Arrays.copyOfRange(file, PREAMBLE + BLOB_HEADER, PREAMBLE + BLOB_HEADER + length);
    }

    /**
     * Decrypts a save.
     *
     * @param file  file bytes
     * @param keyId id of the given key
     * @param key   secret
     * @return metadata and payload
     * @throws OpenException with the failure code
     */
    public static CrossSaveCipher.Opened open(byte[] file, int keyId, byte[] key) throws OpenException {
        checkStructure(file);
        if (ByteBuffer.wrap(file).getInt(4) != keyId) {
            throw new OpenException(Failure.WRONG_KEY_ID);
        }
        try {
            return cipher(keyId, key).open(Arrays.copyOfRange(file, PREAMBLE, file.length));
        } catch (AEADBadTagException e) {
            throw new OpenException(Failure.AEAD_TAG_MISMATCH);
        }
    }

    /** The key id takes part in the key derivation, so a forged id fails the tag. */
    private static CrossSaveCipher cipher(int keyId, byte[] key) {
        return new CrossSaveCipher(key,
                ByteBuffer.allocate(SALT.length + Integer.BYTES).put(SALT).putInt(keyId).array());
    }

    private static void checkStructure(byte[] file) throws OpenException {
        if (file.length < PREAMBLE) {
            throw new OpenException(Failure.TRUNCATED_STREAM);
        }
        ByteBuffer in = ByteBuffer.wrap(file);
        if (in.getInt(0) != MAGIC || in.getInt(12) != crc(file)) {
            throw new OpenException(Failure.HEADER_CORRUPT);
        }
        long expected = (long) PREAMBLE + in.getInt(8);
        if (in.getInt(8) < BLOB_HEADER || file.length > expected) {
            throw new OpenException(Failure.HEADER_CORRUPT);
        }
        if (file.length < expected) {
            throw new OpenException(Failure.TRUNCATED_STREAM);
        }
    }

    private static int crc(byte[] file) {
        CRC32C crc = new CRC32C();
        crc.update(file, 0, 12);
        return (int) crc.getValue();
    }
}
