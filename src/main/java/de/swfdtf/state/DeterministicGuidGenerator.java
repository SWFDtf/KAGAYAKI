package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/** Reproducible version 5 UUIDs from run seed, scope and counter ({@code #2330}). */
public final class DeterministicGuidGenerator {

    private final long runSeed;
    private final String scope;
    private long counter;

    /**
     * Creates a generator.
     *
     * @param runSeed seed of the run
     * @param scope   for example the minigame
     */
    public DeterministicGuidGenerator(long runSeed, String scope) {
        this.runSeed = runSeed;
        this.scope = scope;
    }

    /**
     * Next id.
     *
     * @return UUID version 5
     */
    public UUID next() {
        byte[] name = scope.getBytes(StandardCharsets.UTF_8);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(ByteBuffer.allocate(20 + name.length)
                    .putLong(runSeed).putInt(name.length).put(name).putLong(counter++).array());
            hash[6] = (byte) (hash[6] & 0x0F | 0x50);
            hash[8] = (byte) (hash[8] & 0x3F | 0x80);
            ByteBuffer bits = ByteBuffer.wrap(hash);
            return new UUID(bits.getLong(), bits.getLong());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
