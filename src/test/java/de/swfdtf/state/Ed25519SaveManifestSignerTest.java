package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.SignatureException;
import java.util.Arrays;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #2241}: gefälschter Achievement-Flag-Patch scheitert bei {@code Ed25519.verify()} trotz Kenntnis des
 * öffentlichen Schlüssels.
 */
class Ed25519SaveManifestSignerTest {

    private static Map<String, String> manifest() {
        Map<String, String> entries = new TreeMap<>();
        entries.put("save.slot", "3");
        entries.put("save.sha256", "9f2c1a");
        entries.put("achievement.apple_refused", "0");
        entries.put("achievement.true_ending", "0");
        entries.put("speedrun.split.1", "183422");
        entries.put("speedrun.split.2", "402117");
        return entries;
    }

    @Test
    void genuineManifestVerifiesWithPublicKeyOnly() throws Exception {
        KeyPair studio = Ed25519.generateKeyPair();
        byte[] signed = new Ed25519SaveManifestSigner(studio.getPrivate()).sign(manifest());

        // Der Client kennt nur die rohen 32 Bytes des öffentlichen Schlüssels.
        PublicKey clientKey = Ed25519.publicKeyFromRaw(Ed25519.rawPublicKey(studio.getPublic()));
        SortedMap<String, String> verified = Ed25519SaveManifestSigner.verify(clientKey, signed);
        assertEquals(manifest(), verified);
        assertEquals("0", verified.get("achievement.true_ending"));
    }

    @Test
    void forgedAchievementFlagPatchFailsEd25519Verify() throws Exception {
        KeyPair studio = Ed25519.generateKeyPair();
        PublicKey publicKey = studio.getPublic();
        byte[] signed = new Ed25519SaveManifestSigner(studio.getPrivate()).sign(manifest());

        // Angriff 1: Flag im Save-Byte-Strom direkt patchen ("0" → "1").
        byte[] patched = patchTrueEndingFlag(signed);
        assertFalse(Arrays.equals(signed, patched));
        byte[] patchedManifest = manifestBytes(patched);
        byte[] signature = Arrays.copyOfRange(patched, patched.length - Ed25519.SIGNATURE_LENGTH, patched.length);
        assertEquals("1", Ed25519SaveManifestSigner.parseCanonical(patchedManifest).get("achievement.true_ending"));
        assertFalse(Ed25519.verify(publicKey, patchedManifest, signature));
        assertThrows(SignatureException.class, () -> Ed25519SaveManifestSigner.verify(publicKey, patched));

        // Angriff 2: Manifest mit dem Flag neu kanonisieren und alte Signatur weiterverwenden.
        Map<String, String> forged = new TreeMap<>(manifest());
        forged.put("achievement.true_ending", "1");
        assertFalse(Ed25519.verify(publicKey, Ed25519SaveManifestSigner.canonicalBytes(forged), signature));

        // Angriff 3: Der Angreifer kennt den öffentlichen Schlüssel und signiert mit eigenem Schlüsselpaar neu.
        KeyPair attacker = Ed25519.generateKeyPair();
        byte[] resigned = new Ed25519SaveManifestSigner(attacker.getPrivate()).sign(forged);
        byte[] resignedSignature = Arrays.copyOfRange(resigned, resigned.length - Ed25519.SIGNATURE_LENGTH,
                resigned.length);
        assertFalse(Ed25519.verify(publicKey, manifestBytes(resigned), resignedSignature));
        assertThrows(SignatureException.class, () -> Ed25519SaveManifestSigner.verify(publicKey, resigned));

        // Das Original bleibt gültig.
        assertTrue(Ed25519.verify(publicKey, manifestBytes(signed),
                Arrays.copyOfRange(signed, signed.length - Ed25519.SIGNATURE_LENGTH, signed.length)));
    }

    @Test
    void truncatedOrForeignBlobsAreRejected() {
        KeyPair studio = Ed25519.generateKeyPair();
        assertThrows(SignatureException.class,
                () -> Ed25519SaveManifestSigner.verify(studio.getPublic(), new byte[10]));
        assertThrows(SignatureException.class, () -> Ed25519SaveManifestSigner.verify(studio.getPublic(),
                "KSIG garbage that is long enough to pass the length check of the verifier ...."
                        .getBytes(StandardCharsets.US_ASCII)));
        assertFalse(Ed25519.verify(studio.getPublic(), new byte[] {1}, new byte[63]));
    }

    private static byte[] manifestBytes(byte[] signed) {
        int length = ByteBuffer.wrap(signed, 5, 4).getInt();
        return Arrays.copyOfRange(signed, 9, 9 + length);
    }

    private static byte[] patchTrueEndingFlag(byte[] signed) {
        byte[] key = "achievement.true_ending".getBytes(StandardCharsets.UTF_8);
        byte[] copy = signed.clone();
        for (int i = 0; i + key.length < copy.length; i++) {
            if (Arrays.equals(copy, i, i + key.length, key, 0, key.length)) {
                int valuePos = i + key.length + 4;
                copy[valuePos] = '1';
                return copy;
            }
        }
        throw new AssertionError("flag not found");
    }
}
