package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.security.SecureRandom;

/**
 * 192-bit XChaCha nonces for repeated saves of one slot ({@code #2288}): 128 random bits fixed per generator plus a
 * 64-bit counter, so one generator never repeats and two generators collide only if their random parts do.
 */
public final class PerSlotNonceGenerator {

    /** Nonce length in bytes. */
    public static final int LENGTH = 24;

    private final byte[] prefix = new byte[16];
    private long counter;

    /**
     * Creates a generator.
     *
     * @param random entropy source
     */
    public PerSlotNonceGenerator(SecureRandom random) {
        random.nextBytes(prefix);
    }

    /**
     * Next nonce.
     *
     * @return fresh 24-byte array
     */
    public synchronized byte[] next() {
        counter = Math.incrementExact(counter);
        return ByteBuffer.allocate(LENGTH).put(prefix).putLong(counter).array();
    }
}
