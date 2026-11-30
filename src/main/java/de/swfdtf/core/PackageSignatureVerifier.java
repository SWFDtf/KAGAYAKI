package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Prüfung abgetrennter Ed25519-Signaturen für {@code .vpak}-Archive und Plugin-Module ({@code #3225}).
 *
 * <p>Neben jeder signierten Datei liegt eine Signaturdatei {@code <datei>.sig}. Sie enthält ein
 * {@link PublisherCertificate Herausgeber-Zertifikat} (öffentlicher Ed25519-Schlüssel, Ablaufdatum, signiert von
 * einem Wurzelschlüssel des {@link TrustStore}) und eine Ed25519-Signatur des Herausgebers über ein
 * Signatur-Manifest: SHA-256 des Kopfbereichs (die ersten {@code headerLength} Bytes), SHA-256 der gesamten Datei
 * und die Dateilänge. Die Prüfung erfolgt <em>vor</em> dem Mounten bzw. Laden in dieser Reihenfolge: Zertifikat
 * gegen den Trust-Store, Manifest-Signatur, dann der Kopfbereich — eine Abweichung dort führt sofort, ohne den
 * Rest der Datei zu lesen oder irgendetwas zu extrahieren, zu einer {@link SecurityException} — und zuletzt der
 * Hash über die gesamte Datei. Kryptographie ausschließlich über {@code java.security} (Ed25519 seit JDK 15).</p>
 */
public final class PackageSignatureVerifier {

    /** Dateiendung der abgetrennten Signatur. */
    public static final String SIGNATURE_SUFFIX = ".sig";

    /** Standardlänge des gesondert gehashten Kopfbereichs in Bytes. */
    public static final int DEFAULT_HEADER_LENGTH = 4096;

    private static final byte[] SIG_MAGIC = "KSIG".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] CERT_MAGIC = "KCRT".getBytes(StandardCharsets.US_ASCII);
    private static final int FORMAT_VERSION = 1;
    private static final String ALGORITHM = "Ed25519";

    private final TrustStore trustStore;
    private final Clock clock;

    /**
     * Erzeugt einen Verifier.
     *
     * @param trustStore vertrauenswürdige Wurzelschlüssel
     * @param clock      Uhr für die Ablaufprüfung der Zertifikate
     */
    public PackageSignatureVerifier(TrustStore trustStore, Clock clock) {
        this.trustStore = Objects.requireNonNull(trustStore, "trustStore");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Vertrauenswürdige Ed25519-Wurzelschlüssel nach Schlüssel-ID.
     */
    public static final class TrustStore {

        private final Map<String, PublicKey> roots = new LinkedHashMap<>();

        /**
         * Erzeugt einen leeren Trust-Store.
         */
        public TrustStore() {
        }

        /**
         * Nimmt einen Wurzelschlüssel auf.
         *
         * @param rootKey öffentlicher Ed25519-Schlüssel
         * @return dieser Trust-Store
         */
        public synchronized TrustStore addRoot(PublicKey rootKey) {
            roots.put(keyId(rootKey), rootKey);
            return this;
        }

        /**
         * Sucht einen Wurzelschlüssel.
         *
         * @param keyId Schlüssel-ID ({@link #keyId(PublicKey)})
         * @return Schlüssel oder {@code null}
         */
        public synchronized PublicKey root(String keyId) {
            return roots.get(keyId);
        }
    }

    /**
     * Herausgeber-Zertifikat: bindet einen Ed25519-Schlüssel an einen Namen, signiert von einem Wurzelschlüssel.
     *
     * @param subject      Herausgebername
     * @param publicKey    X.509-kodierter öffentlicher Ed25519-Schlüssel des Herausgebers
     * @param notAfter     Ablaufzeitpunkt (Epoch-Sekunden)
     * @param issuerKeyId  Schlüssel-ID des ausstellenden Wurzelschlüssels
     * @param signature    Ed25519-Signatur des Ausstellers über die übrigen Felder
     */
    public record PublisherCertificate(String subject, byte[] publicKey, long notAfter, String issuerKeyId,
                                       byte[] signature) {

        /**
         * Kopiert die Byte-Felder.
         *
         * @param subject     Herausgebername
         * @param publicKey   öffentlicher Schlüssel
         * @param notAfter    Ablaufzeitpunkt
         * @param issuerKeyId Aussteller-ID
         * @param signature   Signatur
         */
        public PublisherCertificate {
            Objects.requireNonNull(subject, "subject");
            Objects.requireNonNull(issuerKeyId, "issuerKeyId");
            publicKey = publicKey.clone();
            signature = signature.clone();
        }

        /**
         * Stellt ein Zertifikat mit einem Wurzelschlüssel aus.
         *
         * @param subject      Herausgebername
         * @param publisherKey öffentlicher Schlüssel des Herausgebers
         * @param notAfter     Ablaufzeitpunkt
         * @param rootPublic   öffentlicher Wurzelschlüssel
         * @param rootPrivate  privater Wurzelschlüssel
         * @return Zertifikat
         * @throws GeneralSecurityException bei Kryptofehlern
         */
        public static PublisherCertificate issue(String subject, PublicKey publisherKey, Instant notAfter,
                                                 PublicKey rootPublic, PrivateKey rootPrivate)
                throws GeneralSecurityException {
            PublisherCertificate unsigned = new PublisherCertificate(subject, publisherKey.getEncoded(),
                    notAfter.getEpochSecond(), keyId(rootPublic), new byte[0]);
            Signature signer = Signature.getInstance(ALGORITHM);
            signer.initSign(rootPrivate);
            signer.update(unsigned.toBeSigned());
            return new PublisherCertificate(subject, unsigned.publicKey, unsigned.notAfter, unsigned.issuerKeyId,
                    signer.sign());
        }

        /**
         * Öffentlicher Schlüssel als Kopie.
         *
         * @return X.509-kodierter Schlüssel
         */
        @Override
        public byte[] publicKey() {
            return publicKey.clone();
        }

        /**
         * Signatur als Kopie.
         *
         * @return Signatur
         */
        @Override
        public byte[] signature() {
            return signature.clone();
        }

        byte[] toBeSigned() {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.write(CERT_MAGIC);
                out.writeUTF(subject);
                out.writeShort(publicKey.length);
                out.write(publicKey);
                out.writeLong(notAfter);
                out.writeUTF(issuerKeyId);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return bytes.toByteArray();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PublisherCertificate that && subject.equals(that.subject)
                    && Arrays.equals(publicKey, that.publicKey) && notAfter == that.notAfter
                    && issuerKeyId.equals(that.issuerKeyId) && Arrays.equals(signature, that.signature);
        }

        @Override
        public int hashCode() {
            return Objects.hash(subject, Arrays.hashCode(publicKey), notAfter, issuerKeyId,
                    Arrays.hashCode(signature));
        }

        @Override
        public String toString() {
            return "PublisherCertificate[" + subject + ", issuer=" + issuerKeyId + "]";
        }
    }

    /**
     * Ergebnis einer erfolgreichen Prüfung.
     *
     * @param publisher  Herausgebername aus dem Zertifikat
     * @param fileSha256 SHA-256 der Datei (hex)
     * @param bytesRead  gelesene Bytes
     */
    public record VerifiedPackage(String publisher, String fileSha256, long bytesRead) {
    }

    /**
     * Schlüssel-ID: die ersten 16 Hex-Zeichen von SHA-256 des X.509-kodierten Schlüssels.
     *
     * @param key öffentlicher Schlüssel
     * @return Schlüssel-ID
     */
    public static String keyId(PublicKey key) {
        return HexFormat.of().formatHex(sha256().digest(key.getEncoded()), 0, 8);
    }

    /**
     * Signiert eine Datei und schreibt {@code <datei>.sig}.
     *
     * @param file         zu signierende Datei
     * @param headerLength Länge des gesondert gehashten Kopfbereichs
     * @param certificate  Herausgeber-Zertifikat
     * @param publisherKey privater Herausgeber-Schlüssel
     * @return Pfad der Signaturdatei
     * @throws IOException              bei Dateifehlern
     * @throws GeneralSecurityException bei Kryptofehlern
     */
    public static Path signFile(Path file, int headerLength, PublisherCertificate certificate,
                                PrivateKey publisherKey) throws IOException, GeneralSecurityException {
        byte[] signature;
        try (InputStream in = Files.newInputStream(file)) {
            signature = sign(in, headerLength, certificate, publisherKey);
        }
        Path sigFile = signatureFileFor(file);
        Files.write(sigFile, signature);
        return sigFile;
    }

    /**
     * Erzeugt eine abgetrennte Signatur für einen Datenstrom.
     *
     * @param data         Daten
     * @param headerLength Länge des Kopfbereichs ({@code > 0})
     * @param certificate  Herausgeber-Zertifikat
     * @param publisherKey privater Herausgeber-Schlüssel
     * @return Signaturdatei-Inhalt
     * @throws IOException              bei Lesefehlern
     * @throws GeneralSecurityException bei Kryptofehlern
     */
    public static byte[] sign(InputStream data, int headerLength, PublisherCertificate certificate,
                              PrivateKey publisherKey) throws IOException, GeneralSecurityException {
        if (headerLength <= 0) {
            throw new IllegalArgumentException("headerLength muss positiv sein");
        }
        MessageDigest full = sha256();
        byte[] header = data.readNBytes(headerLength);
        full.update(header);
        long length = header.length + digestRest(data, full);
        byte[] manifest = manifest(headerLength, sha256().digest(header), full.digest(), length);
        Signature signer = Signature.getInstance(ALGORITHM);
        signer.initSign(publisherKey);
        signer.update(manifest);
        byte[] cert = encodeCertificate(certificate);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.write(SIG_MAGIC);
            out.writeByte(FORMAT_VERSION);
            out.writeShort(cert.length);
            out.write(cert);
            out.write(manifest);
            byte[] sig = signer.sign();
            out.writeShort(sig.length);
            out.write(sig);
        }
        return bytes.toByteArray();
    }

    /**
     * Pfad der abgetrennten Signatur einer Datei.
     *
     * @param file Datei
     * @return {@code <datei>.sig}
     */
    public static Path signatureFileFor(Path file) {
        return file.resolveSibling(file.getFileName() + SIGNATURE_SUFFIX);
    }

    /**
     * Prüft eine Datei gegen ihre abgetrennte Signatur {@code <datei>.sig}.
     *
     * @param file Datei
     * @return Prüfergebnis
     * @throws SecurityException wenn Signatur fehlt, ungültig ist oder die Datei manipuliert wurde
     */
    public VerifiedPackage verifyFile(Path file) {
        Path sigFile = signatureFileFor(file);
        if (!Files.isRegularFile(sigFile)) {
            throw new SecurityException("Keine Signatur für " + file.getFileName() + " gefunden");
        }
        try (InputStream in = Files.newInputStream(file)) {
            return verify(in, Files.readAllBytes(sigFile));
        } catch (IOException e) {
            throw new SecurityException("Signaturprüfung von " + file.getFileName() + " fehlgeschlagen", e);
        }
    }

    /**
     * Prüft einen Datenstrom gegen eine abgetrennte Signatur. Bei manipuliertem Kopfbereich wird nach dem Lesen der
     * ersten {@code headerLength} Bytes abgebrochen.
     *
     * @param data              Daten
     * @param detachedSignature Inhalt der Signaturdatei
     * @return Prüfergebnis
     * @throws IOException       bei Lesefehlern
     * @throws SecurityException bei ungültiger Signatur, unbekanntem Aussteller, abgelaufenem Zertifikat oder
     *                           abweichenden Bytes
     */
    public VerifiedPackage verify(InputStream data, byte[] detachedSignature) throws IOException {
        DataInputStream sig = new DataInputStream(new ByteArrayInputStream(detachedSignature));
        byte[] magic = sig.readNBytes(4);
        if (!Arrays.equals(magic, SIG_MAGIC) || sig.readUnsignedByte() != FORMAT_VERSION) {
            throw new SecurityException("Unbekanntes Signaturformat");
        }
        PublisherCertificate certificate;
        byte[] manifest;
        byte[] signatureBytes;
        try {
            certificate = decodeCertificate(sig.readNBytes(sig.readUnsignedShort()));
            manifest = sig.readNBytes(4 + 4 + 32 + 32 + 8);
            signatureBytes = sig.readNBytes(sig.readUnsignedShort());
        } catch (IOException e) {
            throw new SecurityException("Beschädigte Signaturdatei", e);
        }
        PublicKey publisherKey = verifyCertificate(certificate);
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(publisherKey);
            verifier.update(manifest);
            if (!verifier.verify(signatureBytes)) {
                throw new SecurityException("Ed25519-Signatur des Herausgebers ungültig");
            }
        } catch (GeneralSecurityException e) {
            throw new SecurityException("Ed25519-Signatur nicht prüfbar", e);
        }
        DataInputStream m = new DataInputStream(new ByteArrayInputStream(manifest));
        m.readInt();
        int headerLength = m.readInt();
        byte[] headerHash = m.readNBytes(32);
        byte[] fileHash = m.readNBytes(32);
        long expectedLength = m.readLong();

        byte[] header = data.readNBytes(headerLength);
        if (!MessageDigest.isEqual(sha256().digest(header), headerHash)) {
            throw new SecurityException("Archivkopf manipuliert (SHA-256 der ersten " + headerLength
                    + " Bytes stimmt nicht) — Laden abgebrochen");
        }
        MessageDigest full = sha256();
        full.update(header);
        long length = header.length + digestRest(data, full);
        byte[] actual = full.digest();
        if (length != expectedLength || !MessageDigest.isEqual(actual, fileHash)) {
            throw new SecurityException("Dateiinhalt manipuliert (Hash oder Länge weicht ab)");
        }
        return new VerifiedPackage(certificate.subject(), HexFormat.of().formatHex(actual), length);
    }

    private PublicKey verifyCertificate(PublisherCertificate certificate) {
        PublicKey root = trustStore.root(certificate.issuerKeyId());
        if (root == null) {
            throw new SecurityException("Zertifikat von unbekanntem Aussteller " + certificate.issuerKeyId());
        }
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(root);
            verifier.update(certificate.toBeSigned());
            if (!verifier.verify(certificate.signature)) {
                throw new SecurityException("Zertifikatssignatur ungültig für " + certificate.subject());
            }
            if (clock.instant().getEpochSecond() > certificate.notAfter()) {
                throw new SecurityException("Zertifikat abgelaufen: " + certificate.subject());
            }
            return KeyFactory.getInstance(ALGORITHM).generatePublic(new X509EncodedKeySpec(certificate.publicKey));
        } catch (GeneralSecurityException e) {
            throw new SecurityException("Zertifikat nicht prüfbar: " + certificate.subject(), e);
        }
    }

    private static byte[] manifest(int headerLength, byte[] headerHash, byte[] fileHash, long length) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.write(SIG_MAGIC);
            out.writeInt(headerLength);
            out.write(headerHash);
            out.write(fileHash);
            out.writeLong(length);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    private static byte[] encodeCertificate(PublisherCertificate certificate) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            byte[] tbs = certificate.toBeSigned();
            out.writeShort(tbs.length);
            out.write(tbs);
            out.writeShort(certificate.signature.length);
            out.write(certificate.signature);
        }
        return bytes.toByteArray();
    }

    private static PublisherCertificate decodeCertificate(byte[] encoded) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(encoded));
        DataInputStream tbs = new DataInputStream(new ByteArrayInputStream(
                in.readNBytes(in.readUnsignedShort())));
        if (!Arrays.equals(tbs.readNBytes(4), CERT_MAGIC)) {
            throw new IOException("Kein Herausgeber-Zertifikat");
        }
        String subject = tbs.readUTF();
        byte[] key = tbs.readNBytes(tbs.readUnsignedShort());
        long notAfter = tbs.readLong();
        String issuer = tbs.readUTF();
        byte[] signature = in.readNBytes(in.readUnsignedShort());
        return new PublisherCertificate(subject, key, notAfter, issuer, signature);
    }

    private static long digestRest(InputStream data, MessageDigest digest) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        int read;
        while ((read = data.read(buffer)) > 0) {
            digest.update(buffer, 0, read);
            total += read;
        }
        return total;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
