package de.swfdtf.tools;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertPathValidator;
import java.security.cert.CertificateFactory;
import java.security.cert.PKIXParameters;
import java.security.cert.TrustAnchor;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Authenticode-Signatur (SHA-256, RSA) mit RFC-3161-Zeitstempel für {@code .exe}/{@code .dll} in reinem Java,
 * lauffähig auf Linux, macOS und Windows ({@code #2832}).
 *
 * <p>{@link #sign} hängt die PKCS#7-Signatur als {@code WIN_CERTIFICATE} an die PE-Datei; {@link #verify} prüft
 * sie ohne Netzzugriff (keine Sperrlisten): PE-Digest, Signatur, Zeitstempel-Token, Signaturkette zum
 * Zeitstempelzeitpunkt und TSA-Kette zum Prüfzeitpunkt. Damit bleibt die Signatur nach Ablauf des
 * Blattzertifikats gültig. {@code .msi}-Installer (OLE-Container) signiert diese Klasse <b>nicht</b>; dafür
 * liefert {@link #externalCommand} den Aufruf von {@code osslsigncode} bzw. {@code signtool}.</p>
 */
public final class AuthenticodeSigner {

    private static final String SIGNED_DATA = "1.2.840.113549.1.7.2";
    private static final String SPC_INDIRECT = "1.3.6.1.4.1.311.2.1.4";
    private static final String SPC_PE_IMAGE = "1.3.6.1.4.1.311.2.1.15";
    private static final String RFC3161_ATTR = "1.3.6.1.4.1.311.3.3.1";
    private static final String SHA256 = "2.16.840.1.101.3.4.2.1";
    private static final String SHA384 = "2.16.840.1.101.3.4.2.2";
    private static final String SHA512 = "2.16.840.1.101.3.4.2.3";
    private static final String RSA = "1.2.840.113549.1.1.1";
    private static final String CONTENT_TYPE = "1.2.840.113549.1.9.3";
    private static final String MESSAGE_DIGEST = "1.2.840.113549.1.9.4";
    private static final String TST_INFO = "1.2.840.113549.1.9.16.1.4";
    private static final String EKU_CODE_SIGNING = "1.3.6.1.5.5.7.3.3";
    private static final String EKU_TIMESTAMPING = "1.3.6.1.5.5.7.3.8";
    private static final long MAX_PE = 512L << 20;

    /** Liefert zu einer RFC-3161-Anfrage (DER) die Antwort (DER). */
    @FunctionalInterface
    public interface Timestamper {
        /**
         * Fordert einen Zeitstempel an.
         *
         * @param request {@code TimeStampReq}
         * @return {@code TimeStampResp}
         * @throws IOException bei Übertragungsfehlern
         */
        byte[] timestamp(byte[] request) throws IOException;
    }

    /**
     * Ergebnis einer erfolgreichen Prüfung.
     *
     * @param signer     Signaturzertifikat
     * @param timestamp  Zeitpunkt aus dem Zeitstempel oder {@code null}
     * @param authority  TSA-Zertifikat oder {@code null}
     */
    public record Verification(X509Certificate signer, Instant timestamp, X509Certificate authority) {
    }

    private record Layout(int checksum, int securityEntry, int tableOffset, int tableSize) {
    }

    private AuthenticodeSigner() {
    }

    /**
     * Zeitstempeldienst über HTTP.
     *
     * @param url Adresse der TSA
     * @return Timestamper
     */
    public static Timestamper http(URI url) {
        return request -> {
            HttpRequest post = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/timestamp-query")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(request)).build();
            try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
                HttpResponse<InputStream> response = client.send(post, HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream body = response.body()) {
                    if (response.statusCode() != 200) {
                        throw new IOException("TSA antwortet mit HTTP " + response.statusCode());
                    }
                    return body.readNBytes(1 << 20);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IOException("Zeitstempel unterbrochen", ex);
            }
        };
    }

    /**
     * Signiert eine PE-Datei an Ort und Stelle.
     *
     * @param exe         unsignierte {@code .exe}/{@code .dll}
     * @param key         RSA-Schlüssel
     * @param chain       Zertifikatskette, Blatt zuerst
     * @param timestamper Zeitstempeldienst oder {@code null} (dann läuft die Signatur mit dem Zertifikat ab)
     * @throws IOException              bei ungültiger PE-Datei oder TSA-Fehlern
     * @throws GeneralSecurityException bei Signaturfehlern
     */
    public static void sign(Path exe, PrivateKey key, List<X509Certificate> chain, Timestamper timestamper)
            throws IOException, GeneralSecurityException {
        byte[] file = readPe(exe);
        Layout layout = layout(file);
        if (layout.tableSize() != 0) {
            throw new IOException("Datei ist bereits signiert: " + exe);
        }
        byte[] padded = Arrays.copyOf(file, (file.length + 7) & ~7);
        byte[] digest = peDigest(padded, layout, padded.length);
        byte[] algorithm = Asn1Der.sequence(Asn1Der.oid(SHA256), Asn1Der.of(Asn1Der.NULL));
        byte[] obsolete = "<<<Obsolete>>>".getBytes(StandardCharsets.UTF_16BE);
        byte[] peImage = Asn1Der.sequence(Asn1Der.of(Asn1Der.BIT_STRING, new byte[] {0}),
                Asn1Der.of(0xA0, Asn1Der.of(0xA2, Asn1Der.of(0x80, obsolete))));
        byte[] indirect = Asn1Der.sequence(
                Asn1Der.sequence(Asn1Der.oid(SPC_PE_IMAGE), peImage),
                Asn1Der.sequence(algorithm, Asn1Der.of(Asn1Der.OCTET_STRING, digest)));
        byte[] contentDigest = sha256(Asn1Der.parse(indirect).content());
        byte[] attributes = Asn1Der.set(
                Asn1Der.sequence(Asn1Der.oid(CONTENT_TYPE), Asn1Der.set(Asn1Der.oid(SPC_INDIRECT))),
                Asn1Der.sequence(Asn1Der.oid(MESSAGE_DIGEST),
                        Asn1Der.set(Asn1Der.of(Asn1Der.OCTET_STRING, contentDigest))));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(attributes);
        byte[] signed = signature.sign();
        byte[] implicit = attributes.clone();
        implicit[0] = (byte) 0xA0;
        X509Certificate leaf = chain.get(0);
        List<byte[]> signer = new ArrayList<>(List.of(
                Asn1Der.of(Asn1Der.INTEGER, new byte[] {1}),
                Asn1Der.sequence(leaf.getIssuerX500Principal().getEncoded(),
                        Asn1Der.of(Asn1Der.INTEGER, leaf.getSerialNumber().toByteArray())),
                algorithm, implicit,
                Asn1Der.sequence(Asn1Der.oid(RSA), Asn1Der.of(Asn1Der.NULL)),
                Asn1Der.of(Asn1Der.OCTET_STRING, signed)));
        if (timestamper != null) {
            byte[] token = requestToken(timestamper, sha256(signed));
            signer.add(Asn1Der.of(0xA1, Asn1Der.sequence(Asn1Der.oid(RFC3161_ATTR), Asn1Der.set(token))));
        }
        List<byte[]> certificates = new ArrayList<>();
        for (X509Certificate certificate : chain) {
            certificates.add(certificate.getEncoded());
        }
        byte[] pkcs7 = Asn1Der.sequence(Asn1Der.oid(SIGNED_DATA), Asn1Der.of(0xA0, Asn1Der.sequence(
                Asn1Der.of(Asn1Der.INTEGER, new byte[] {1}),
                Asn1Der.set(algorithm),
                Asn1Der.sequence(Asn1Der.oid(SPC_INDIRECT), Asn1Der.of(0xA0, indirect)),
                Asn1Der.of(0xA0, certificates.toArray(byte[][]::new)),
                Asn1Der.set(Asn1Der.sequence(signer.toArray(byte[][]::new))))));

        int entryLength = (8 + pkcs7.length + 7) & ~7;
        ByteBuffer out = ByteBuffer.allocate(padded.length + entryLength).order(ByteOrder.LITTLE_ENDIAN);
        out.put(padded).putInt(entryLength).putShort((short) 0x0200).putShort((short) 0x0002).put(pkcs7);
        out.putInt(layout.securityEntry(), padded.length).putInt(layout.securityEntry() + 4, entryLength);
        out.putInt(layout.checksum(), checksum(out.array(), layout.checksum()));
        Path tmp = Files.createTempFile(exe.toAbsolutePath().getParent(), "sign", ".part");
        try {
            Files.write(tmp, out.array());
            Files.move(tmp, exe, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /**
     * Prüft eine signierte PE-Datei ohne Netzzugriff.
     *
     * @param exe     signierte Datei
     * @param anchors vertrauenswürdige Wurzelzertifikate (Signatur und TSA)
     * @param at      Prüfzeitpunkt
     * @return Ergebnis
     * @throws IOException              bei beschädigter Datei oder Struktur
     * @throws GeneralSecurityException bei jeder ungültigen Signatur, Kette oder Abweichung
     */
    public static Verification verify(Path exe, Set<X509Certificate> anchors, Instant at)
            throws IOException, GeneralSecurityException {
        byte[] file = readPe(exe);
        Layout layout = layout(file);
        int offset = layout.tableOffset();
        if (layout.tableSize() < 8 || offset < 0 || offset > file.length
                || layout.tableSize() != file.length - offset) {
            throw new GeneralSecurityException("Keine Signaturtabelle am Dateiende");
        }
        byte[] pkcs7 = Arrays.copyOfRange(file, offset + 8, file.length);
        Asn1Der.Node signedData = Asn1Der.parse(pkcs7).child(1).child(0);
        Asn1Der.Node content = signedData.child(2);
        require(Arrays.equals(content.child(0).encoded(), Asn1Der.oid(SPC_INDIRECT)), "Kein Authenticode-Inhalt");
        Asn1Der.Node indirect = content.child(1).child(0);
        byte[] expected = indirect.child(1).child(1).content();
        require(MessageDigest.isEqual(expected, peDigest(file, layout, offset)), "PE-Inhalt wurde verändert");
        List<X509Certificate> certificates = certificates(signedData);
        Asn1Der.Node signerInfo = last(signedData).child(0);
        X509Certificate signer = verifySigner(signerInfo, certificates, indirect.content());

        Instant timestamp = null;
        X509Certificate authority = null;
        for (Asn1Der.Node field : signerInfo.children()) {
            if (field.tag() == 0xA1 && Arrays.equals(field.child(0).child(0).encoded(), Asn1Der.oid(RFC3161_ATTR))) {
                Asn1Der.Node token = field.child(0).child(1).child(0);
                Asn1Der.Node tsa = token.child(1).child(0);
                Asn1Der.Node encapsulated = tsa.child(2);
                require(Arrays.equals(encapsulated.child(0).encoded(), Asn1Der.oid(TST_INFO)), "Kein TSTInfo");
                byte[] info = encapsulated.child(1).child(0).content();
                List<X509Certificate> tsaCertificates = certificates(tsa);
                authority = verifySigner(last(tsa).child(0), tsaCertificates, info);
                Asn1Der.Node tstInfo = Asn1Der.parse(info);
                byte[] imprint = tstInfo.child(2).child(1).content();
                byte[] signature = signerInfo.child(5).content();
                require(MessageDigest.isEqual(imprint, sha256(signature)), "Zeitstempel gehört nicht zur Signatur");
                timestamp = parseTime(tstInfo.child(4));
                requireUsage(authority, EKU_TIMESTAMPING);
                validateChain(authority, tsaCertificates, anchors, at);
                authority.checkValidity(Date.from(timestamp));
            }
        }
        requireUsage(signer, EKU_CODE_SIGNING);
        validateChain(signer, certificates, anchors, timestamp != null ? timestamp : at);
        return new Verification(signer, timestamp, authority);
    }

    /**
     * Aufruf eines externen Werkzeugs, z. B. für {@code .msi}-Installer.
     *
     * @param windows {@code true}: {@code signtool} mit Zertifikat aus {@code pkcs12}; sonst {@code osslsigncode}
     * @param input   Eingabedatei
     * @param output  Ausgabedatei ({@code osslsigncode}; {@code signtool} signiert {@code input} selbst)
     * @param pkcs12  Zertifikat samt Schlüssel
     * @param passFile Datei mit dem Kennwort (nur {@code osslsigncode}; {@code signtool} fragt selbst)
     * @param tsa     Zeitstempeldienst
     * @return Kommandozeile
     */
    public static List<String> externalCommand(boolean windows, Path input, Path output, Path pkcs12, Path passFile,
                                               URI tsa) {
        if (windows) {
            return List.of("signtool", "sign", "/fd", "SHA256", "/f", pkcs12.toString(), "/tr", tsa.toString(),
                    "/td", "SHA256", input.toString());
        }
        return List.of("osslsigncode", "sign", "-pkcs12", pkcs12.toString(), "-readpass", passFile.toString(), "-h",
                "sha256", "-ts", tsa.toString(), "-in", input.toString(), "-out", output.toString());
    }

    private static byte[] requestToken(Timestamper timestamper, byte[] imprint) throws IOException {
        byte[] nonce = new BigInteger(63, new SecureRandom()).toByteArray();
        byte[] request = Asn1Der.sequence(
                Asn1Der.of(Asn1Der.INTEGER, new byte[] {1}),
                Asn1Der.sequence(Asn1Der.sequence(Asn1Der.oid(SHA256), Asn1Der.of(Asn1Der.NULL)),
                        Asn1Der.of(Asn1Der.OCTET_STRING, imprint)),
                Asn1Der.of(Asn1Der.INTEGER, nonce),
                Asn1Der.of(Asn1Der.BOOLEAN, new byte[] {(byte) 0xFF}));
        Asn1Der.Node response = Asn1Der.parse(timestamper.timestamp(request));
        byte[] status = response.child(0).child(0).content();
        if (status.length != 1 || status[0] > 1 || response.children().size() < 2) {
            throw new IOException("TSA hat die Anfrage abgelehnt");
        }
        return response.child(1).encoded();
    }

    private static List<X509Certificate> certificates(Asn1Der.Node signedData)
            throws IOException, GeneralSecurityException {
        CertificateFactory factory = CertificateFactory.getInstance("X.509");
        List<X509Certificate> certificates = new ArrayList<>();
        for (Asn1Der.Node field : signedData.children()) {
            if (field.tag() == 0xA0) {
                for (Asn1Der.Node certificate : field.children()) {
                    certificates.add((X509Certificate) factory.generateCertificate(
                            new ByteArrayInputStream(certificate.encoded())));
                }
            }
        }
        return certificates;
    }

    private static Asn1Der.Node last(Asn1Der.Node node) throws IOException {
        List<Asn1Der.Node> children = node.children();
        return children.get(children.size() - 1);
    }

    /** Prüft SignerInfo (messageDigest-Attribut und RSA-Signatur) und liefert das Zertifikat. */
    private static X509Certificate verifySigner(Asn1Der.Node signerInfo, List<X509Certificate> certificates,
                                                byte[] content) throws IOException, GeneralSecurityException {
        BigInteger serial = new BigInteger(signerInfo.child(1).child(1).content());
        byte[] issuer = signerInfo.child(1).child(0).encoded();
        X509Certificate signer = certificates.stream()
                .filter(c -> c.getSerialNumber().equals(serial)
                        && Arrays.equals(c.getIssuerX500Principal().getEncoded(), issuer))
                .findFirst().orElseThrow(() -> new GeneralSecurityException("Signaturzertifikat fehlt"));
        String hash = hashName(signerInfo.child(2).child(0).encoded());
        Asn1Der.Node attributes = signerInfo.child(3);
        require(attributes.tag() == 0xA0, "Signierte Attribute fehlen");
        boolean matched = false;
        for (Asn1Der.Node attribute : attributes.children()) {
            if (Arrays.equals(attribute.child(0).encoded(), Asn1Der.oid(MESSAGE_DIGEST))) {
                matched = MessageDigest.isEqual(attribute.child(1).child(0).content(),
                        MessageDigest.getInstance(hash).digest(content));
            }
        }
        require(matched, "messageDigest passt nicht zum Inhalt");
        byte[] signedBytes = attributes.encoded().clone();
        signedBytes[0] = Asn1Der.SET;
        Signature signature = Signature.getInstance(hash.replace("-", "") + "withRSA");
        signature.initVerify(signer.getPublicKey());
        signature.update(signedBytes);
        require(signature.verify(signerInfo.child(5).content()), "Signatur ungültig");
        return signer;
    }

    private static String hashName(byte[] oid) throws GeneralSecurityException {
        if (Arrays.equals(oid, Asn1Der.oid(SHA256))) {
            return "SHA-256";
        }
        if (Arrays.equals(oid, Asn1Der.oid(SHA384))) {
            return "SHA-384";
        }
        if (Arrays.equals(oid, Asn1Der.oid(SHA512))) {
            return "SHA-512";
        }
        throw new GeneralSecurityException("Nicht unterstützter Digest-Algorithmus");
    }

    private static void requireUsage(X509Certificate certificate, String usage) throws GeneralSecurityException {
        List<String> usages = certificate.getExtendedKeyUsage();
        require(usages != null && usages.contains(usage), "Zertifikat ohne passende Schlüsselverwendung");
    }

    private static void validateChain(X509Certificate leaf, List<X509Certificate> pool, Set<X509Certificate> anchors,
                                      Instant at) throws GeneralSecurityException {
        List<X509Certificate> path = new ArrayList<>();
        X509Certificate current = leaf;
        while (!anchors.contains(current) && path.size() <= pool.size()) {
            path.add(current);
            X509Certificate child = current;
            X509Certificate parent = java.util.stream.Stream.concat(anchors.stream(), pool.stream())
                    .filter(c -> !c.equals(child)
                            && c.getSubjectX500Principal().equals(child.getIssuerX500Principal()))
                    .findFirst().orElse(null);
            if (parent == null) {
                break;
            }
            current = parent;
        }
        PKIXParameters parameters = new PKIXParameters(anchors.stream().map(c -> new TrustAnchor(c, null))
                .collect(Collectors.toSet()));
        parameters.setRevocationEnabled(false);
        parameters.setDate(Date.from(at));
        CertPathValidator.getInstance("PKIX")
                .validate(CertificateFactory.getInstance("X.509").generateCertPath(path), parameters);
    }

    private static Instant parseTime(Asn1Der.Node time) throws IOException {
        String text = new String(time.content(), StandardCharsets.US_ASCII);
        if (time.tag() != Asn1Der.GENERALIZED_TIME || text.length() < 15 || !text.endsWith("Z")) {
            throw new IOException("Ungültige Zeitangabe im Zeitstempel");
        }
        return java.time.LocalDateTime.parse(text.substring(0, 14), DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                .toInstant(ZoneOffset.UTC);
    }

    private static byte[] readPe(Path file) throws IOException {
        if (Files.size(file) > MAX_PE) {
            throw new IOException("PE-Datei zu groß: " + file);
        }
        return Files.readAllBytes(file);
    }

    private static Layout layout(byte[] file) throws IOException {
        ByteBuffer pe = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        if (file.length < 0x40 || pe.getShort(0) != 0x5A4D) {
            throw new IOException("Keine PE-Datei (MZ fehlt)");
        }
        int header = pe.getInt(0x3C);
        if (header < 0 || header > file.length - 24 - 152 || pe.getInt(header) != 0x00004550) {
            throw new IOException("Keine PE-Datei (PE-Kopf fehlt)");
        }
        int optional = header + 24;
        int magic = pe.getShort(optional) & 0xFFFF;
        if (magic != 0x10B && magic != 0x20B) {
            throw new IOException("Unbekannter Optional-Header");
        }
        int directories = optional + (magic == 0x10B ? 96 : 112);
        int security = directories + 4 * 8;
        if (security + 8 > file.length || pe.getInt(directories - 4) < 5) {
            throw new IOException("PE ohne Zertifikatstabellen-Eintrag");
        }
        return new Layout(optional + 64, security, pe.getInt(security), pe.getInt(security + 4));
    }

    private static byte[] peDigest(byte[] file, Layout layout, int end) {
        MessageDigest digest = sha256Digest();
        digest.update(file, 0, layout.checksum());
        digest.update(file, layout.checksum() + 4, layout.securityEntry() - layout.checksum() - 4);
        digest.update(file, layout.securityEntry() + 8, end - layout.securityEntry() - 8);
        return digest.digest();
    }

    private static int checksum(byte[] file, int checksumOffset) {
        long sum = 0;
        for (int i = 0; i < file.length; i += 2) {
            if (i == checksumOffset || i == checksumOffset + 2) {
                continue;
            }
            sum += (file[i] & 0xFF) | (i + 1 < file.length ? (file[i + 1] & 0xFF) << 8 : 0);
            sum = (sum & 0xFFFF) + (sum >>> 16);
        }
        sum = (sum & 0xFFFF) + (sum >>> 16);
        return (int) (sum + file.length);
    }

    private static MessageDigest sha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
        }
    }

    private static byte[] sha256(byte[] data) {
        return sha256Digest().digest(data);
    }

    private static void require(boolean condition, String message) throws GeneralSecurityException {
        if (!condition) {
            throw new GeneralSecurityException(message);
        }
    }
}
