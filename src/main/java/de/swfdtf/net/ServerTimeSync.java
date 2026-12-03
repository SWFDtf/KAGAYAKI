package de.swfdtf.net;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.util.function.LongSupplier;

/**
 * Serverzeitabgleich gegen Uhrmanipulation ({@code #5842}).
 *
 * <p>Der Server signiert (Ed25519) {@code "KAGTIME1" · u64 nonce · i64 serverMillis}; der Client prüft die Signatur
 * gegen den fest eingebauten öffentlichen Schlüssel und verankert die Serverzeit an der <em>monotonen</em> Uhr
 * ({@code System.nanoTime}), die sich über die Systemuhr nicht verstellen lässt. {@link #trustedNowMillis()} ist
 * damit unabhängig von der Wanduhr. Ereignisse mit Freischaltzeit werden ausschließlich gegen die vertrauenswürdige
 * Zeit geprüft ({@link #isUnlocked(long)}); ohne gültigen Abgleich bleibt alles gesperrt (fail closed).</p>
 *
 * <p>Manipulation erkennt {@link #isSystemClockTampered()}: weicht die Wanduhr um mehr als die Toleranz von der
 * vertrauenswürdigen Zeit ab, gilt sie als verstellt. Replay alter Antworten verhindert eine pro Anfrage frische
 * Nonce ({@link #newChallenge()}) sowie die Ablehnung rückwärts laufender Serverzeit. Nicht thread-sicher.</p>
 */
public final class ServerTimeSync {

    private static final byte[] MAGIC = {'K', 'A', 'G', 'T', 'I', 'M', 'E', '1'};

    private final PublicKey serverKey;
    private final LongSupplier monotonicNanos;
    private final LongSupplier wallClockMillis;
    private final long toleranceMillis;
    private long pendingNonce;
    private boolean hasPending;
    private boolean synced;
    private long anchorServerMillis;
    private long anchorNanos;
    private long nonceCounter;

    /**
     * Erzeugt einen Abgleich mit den echten Uhren.
     *
     * @param serverKey       öffentlicher Ed25519-Schlüssel des Servers
     * @param toleranceMillis erlaubte Abweichung der Wanduhr von der Serverzeit in Millisekunden
     */
    public ServerTimeSync(PublicKey serverKey, long toleranceMillis) {
        this(serverKey, toleranceMillis, System::nanoTime, System::currentTimeMillis);
    }

    /**
     * Erzeugt einen Abgleich mit injizierbaren Uhren (Tests).
     *
     * @param serverKey       öffentlicher Ed25519-Schlüssel des Servers
     * @param toleranceMillis erlaubte Abweichung der Wanduhr von der Serverzeit in Millisekunden
     * @param monotonicNanos  monotone Uhr
     * @param wallClockMillis Wanduhr (Systemzeit)
     */
    public ServerTimeSync(PublicKey serverKey, long toleranceMillis, LongSupplier monotonicNanos,
                          LongSupplier wallClockMillis) {
        this.serverKey = serverKey;
        this.toleranceMillis = toleranceMillis;
        this.monotonicNanos = monotonicNanos;
        this.wallClockMillis = wallClockMillis;
    }

    /**
     * Serverseitig: signiert einen Zeitstempel für eine Client-Nonce.
     *
     * @param serverKey    privater Ed25519-Schlüssel
     * @param nonce        vom Client gesendete Nonce
     * @param serverMillis Serverzeit in Millisekunden seit der Epoche
     * @return Antwort {@code u64 nonce · i64 serverMillis · signature}
     * @throws GeneralSecurityException bei Signaturfehlern
     */
    public static byte[] sign(PrivateKey serverKey, long nonce, long serverMillis) throws GeneralSecurityException {
        Signature signature = Signature.getInstance("Ed25519");
        signature.initSign(serverKey);
        signature.update(message(nonce, serverMillis));
        byte[] sig = signature.sign();
        return ByteBuffer.allocate(16 + sig.length).putLong(nonce).putLong(serverMillis).put(sig).array();
    }

    /**
     * Beginnt einen Abgleich: erzeugt die Nonce, die der Server signieren muss.
     *
     * @return frische Nonce
     */
    public long newChallenge() {
        pendingNonce = monotonicNanos.getAsLong() * 31 + (++nonceCounter) * 0x9E3779B97F4A7C15L;
        hasPending = true;
        return pendingNonce;
    }

    /**
     * Verarbeitet eine Serverantwort.
     *
     * @param response Antwort aus {@link #sign}
     * @return {@code true}, wenn Signatur, Nonce und Zeitverlauf gültig waren und der Abgleich übernommen wurde
     */
    public boolean accept(byte[] response) {
        if (!hasPending || response == null || response.length <= 16) {
            return false;
        }
        ByteBuffer in = ByteBuffer.wrap(response);
        long nonce = in.getLong();
        long serverMillis = in.getLong();
        byte[] sig = new byte[in.remaining()];
        in.get(sig);
        if (nonce != pendingNonce) {
            return false;
        }
        try {
            Signature signature = Signature.getInstance("Ed25519");
            signature.initVerify(serverKey);
            signature.update(message(nonce, serverMillis));
            if (!signature.verify(sig)) {
                return false;
            }
        } catch (GeneralSecurityException e) {
            return false;
        }
        if (synced && serverMillis < trustedNowMillis()) {
            return false;
        }
        hasPending = false;
        synced = true;
        anchorServerMillis = serverMillis;
        anchorNanos = monotonicNanos.getAsLong();
        return true;
    }

    /**
     * Gibt an, ob ein gültiger Abgleich vorliegt.
     *
     * @return {@code true} nach erfolgreichem {@link #accept}
     */
    public boolean isSynced() {
        return synced;
    }

    /**
     * Vertrauenswürdige Zeit: Server-Anker plus monoton verstrichene Zeit.
     *
     * @return Millisekunden seit der Epoche
     * @throws IllegalStateException wenn noch kein Abgleich erfolgte
     */
    public long trustedNowMillis() {
        if (!synced) {
            throw new IllegalStateException("not synchronised with the server yet");
        }
        return anchorServerMillis + (monotonicNanos.getAsLong() - anchorNanos) / 1_000_000L;
    }

    /**
     * Prüft die Freischaltung eines zukünftigen Ereignisses ausschließlich gegen die vertrauenswürdige Zeit.
     *
     * @param unlockAtMillis Freischaltzeit in Serverzeit
     * @return {@code true} nur bei gültigem Abgleich und erreichter Freischaltzeit
     */
    public boolean isUnlocked(long unlockAtMillis) {
        return synced && trustedNowMillis() >= unlockAtMillis;
    }

    /**
     * Abweichung der Systemuhr von der vertrauenswürdigen Zeit.
     *
     * @return {@code Wanduhr - vertrauenswürdige Zeit} in Millisekunden
     */
    public long systemClockSkewMillis() {
        return wallClockMillis.getAsLong() - trustedNowMillis();
    }

    /**
     * Erkennt eine verstellte Systemuhr.
     *
     * @return {@code true}, wenn die Wanduhr mehr als die Toleranz von der Serverzeit abweicht
     */
    public boolean isSystemClockTampered() {
        return synced && Math.abs(systemClockSkewMillis()) > toleranceMillis;
    }

    private static byte[] message(long nonce, long serverMillis) {
        return ByteBuffer.allocate(MAGIC.length + 16).put(MAGIC).putLong(nonce).putLong(serverMillis).array();
    }
}
