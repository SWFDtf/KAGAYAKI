package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SignatureException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Asymmetrische Manipulationsprüfung für Export-Save-Manifeste sowie Speedrun-/Achievement-Checkpoints
 * ({@code #2241}).
 *
 * <p>Das Manifest ist eine Schlüssel/Wert-Tabelle (z. B. {@code achievement.true_ending=true},
 * {@code speedrun.split.3=183422}), die kanonisch (Schlüssel sortiert, UTF-8, längenpräfixiert) serialisiert und
 * mit Ed25519 signiert wird. Nur der Build-/Server-Signierer hält den privaten Schlüssel; der Client prüft mit dem
 * öffentlichen Schlüssel und kann daraus keine gültige Signatur für geänderte Inhalte erzeugen.</p>
 *
 * <p>Format: {@code "KSIG" | Version 1 | int Manifestlänge | Manifest | 64-Byte-Signatur}; Manifest:
 * {@code "KSMF" | int Anzahl | (int Länge, UTF-8-Schlüssel, int Länge, UTF-8-Wert)*}.</p>
 */
public final class Ed25519SaveManifestSigner {

    private static final byte[] SIGNED_MAGIC = {'K', 'S', 'I', 'G'};
    private static final byte[] MANIFEST_MAGIC = {'K', 'S', 'M', 'F'};
    private static final byte VERSION = 1;

    private final PrivateKey signingKey;

    /**
     * Erzeugt einen Signierer.
     *
     * @param signingKey privater Ed25519-Schlüssel
     */
    public Ed25519SaveManifestSigner(PrivateKey signingKey) {
        this.signingKey = signingKey;
    }

    /**
     * Signiert ein Manifest.
     *
     * @param entries Einträge
     * @return signiertes Manifest
     * @throws InvalidKeyException bei ungeeignetem Schlüssel
     */
    public byte[] sign(Map<String, String> entries) throws InvalidKeyException {
        byte[] manifest = canonicalBytes(entries);
        byte[] signature = Ed25519.sign(signingKey, manifest);
        ByteBuffer out = ByteBuffer.allocate(4 + 1 + 4 + manifest.length + signature.length);
        out.put(SIGNED_MAGIC).put(VERSION).putInt(manifest.length).put(manifest).put(signature);
        return out.array();
    }

    /**
     * Prüft ein signiertes Manifest mit dem öffentlichen Schlüssel und liefert dessen Einträge.
     *
     * @param publicKey     öffentlicher Ed25519-Schlüssel
     * @param signedManifest signiertes Manifest
     * @return unveränderliche, sortierte Einträge
     * @throws SignatureException bei ungültiger Signatur oder beschädigtem Format
     */
    public static SortedMap<String, String> verify(PublicKey publicKey, byte[] signedManifest)
            throws SignatureException {
        ByteBuffer in = ByteBuffer.wrap(signedManifest);
        if (signedManifest.length < 9 + Ed25519.SIGNATURE_LENGTH
                || !Arrays.equals(Arrays.copyOf(signedManifest, 4), SIGNED_MAGIC)) {
            throw new SignatureException("not a signed save manifest");
        }
        in.position(4);
        if (in.get() != VERSION) {
            throw new SignatureException("unsupported manifest version");
        }
        int length = in.getInt();
        if (length < 0 || length != signedManifest.length - 9 - Ed25519.SIGNATURE_LENGTH) {
            throw new SignatureException("manifest length mismatch");
        }
        byte[] manifest = new byte[length];
        in.get(manifest);
        byte[] signature = new byte[Ed25519.SIGNATURE_LENGTH];
        in.get(signature);
        if (!Ed25519.verify(publicKey, manifest, signature)) {
            throw new SignatureException("Ed25519 signature verification failed");
        }
        return parseCanonical(manifest);
    }

    /**
     * Kanonische Bytes eines Manifests (Schlüssel sortiert).
     *
     * @param entries Einträge
     * @return kanonische Kodierung
     */
    public static byte[] canonicalBytes(Map<String, String> entries) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(MANIFEST_MAGIC);
            SortedMap<String, String> sorted = new TreeMap<>(entries);
            out.writeInt(sorted.size());
            for (Map.Entry<String, String> e : sorted.entrySet()) {
                writeString(out, e.getKey());
                writeString(out, e.getValue());
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Liest eine kanonische Manifest-Kodierung.
     *
     * @param manifest kanonische Bytes
     * @return unveränderliche, sortierte Einträge
     * @throws SignatureException bei beschädigtem Format
     */
    public static SortedMap<String, String> parseCanonical(byte[] manifest) throws SignatureException {
        try {
            ByteBuffer in = ByteBuffer.wrap(manifest);
            byte[] magic = new byte[4];
            in.get(magic);
            if (!Arrays.equals(magic, MANIFEST_MAGIC)) {
                throw new SignatureException("bad manifest magic");
            }
            int count = in.getInt();
            SortedMap<String, String> entries = new TreeMap<>();
            for (int i = 0; i < count; i++) {
                entries.put(readString(in), readString(in));
            }
            if (in.hasRemaining()) {
                throw new SignatureException("trailing manifest bytes");
            }
            return Collections.unmodifiableSortedMap(entries);
        } catch (RuntimeException e) {
            throw new SignatureException("corrupt manifest", e);
        }
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(utf8.length);
        out.write(utf8);
    }

    private static String readString(ByteBuffer in) {
        int length = in.getInt();
        if (length < 0 || length > in.remaining()) {
            throw new IllegalArgumentException("bad string length");
        }
        byte[] utf8 = new byte[length];
        in.get(utf8);
        return new String(utf8, StandardCharsets.UTF_8);
    }
}
