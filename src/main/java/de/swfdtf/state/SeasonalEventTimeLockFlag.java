package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;

/**
 * Unlocks a timed bonus only from a server-signed token; the local clock is never read ({@code #2367}).
 */
public final class SeasonalEventTimeLockFlag {

    /**
     * Server statement.
     *
     * @param eventId    event
     * @param opens      start of the window
     * @param closes     end of the window
     * @param serverTime server time when signing
     * @param signature  Ed25519 over the other fields
     */
    public record Token(String eventId, Instant opens, Instant closes, Instant serverTime, byte[] signature) {
    }

    private SeasonalEventTimeLockFlag() {
    }

    /**
     * Server side: issues a token.
     *
     * @param key        server key
     * @param eventId    event
     * @param opens      start
     * @param closes     end
     * @param serverTime now on the server
     * @return signed token
     * @throws InvalidKeyException for a foreign key type
     */
    public static Token sign(PrivateKey key, String eventId, Instant opens, Instant closes, Instant serverTime)
            throws InvalidKeyException {
        return new Token(eventId, opens, closes, serverTime,
                Ed25519.sign(key, message(eventId, opens, closes, serverTime)));
    }

    /**
     * Game side.
     *
     * @param serverKey trusted key
     * @param eventId   event the scene belongs to
     * @param token     stored token, may be {@code null}
     * @return {@code true} if the token is genuine and was issued inside its window
     */
    public static boolean unlocked(PublicKey serverKey, String eventId, Token token) {
        return token != null && token.eventId().equals(eventId)
                && Ed25519.verify(serverKey,
                        message(eventId, token.opens(), token.closes(), token.serverTime()), token.signature())
                && !token.serverTime().isBefore(token.opens()) && token.serverTime().isBefore(token.closes());
    }

    private static byte[] message(String eventId, Instant opens, Instant closes, Instant serverTime) {
        byte[] id = eventId.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(4 + id.length + 24).putInt(id.length).put(id)
                .putLong(opens.getEpochSecond()).putLong(closes.getEpochSecond()).putLong(serverTime.getEpochSecond())
                .array();
    }
}
