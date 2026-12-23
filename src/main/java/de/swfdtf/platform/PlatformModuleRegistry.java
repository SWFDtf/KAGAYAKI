package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;
import java.util.Objects;

/**
 * Verzeichnis-Registry für signierte Plattform-Plugins ({@code #5614}).
 *
 * <p>Jedes Modul besteht aus {@code <id>.pmod} (Deskriptor, siehe {@link PlatformModuleDescriptor}) und
 * {@code <id>.pmod.sig} (Base64-kodierte Ed25519-Signatur über den Bytes des Deskriptors). {@link #load(String)}
 * prüft die Signatur mit dem vertrauenswürdigen Schlüssel, bevor der Deskriptor gelesen wird. Ein Modul ohne gültige
 * Signatur wird abgewiesen, ohne dass Dateiinhalte weiterverarbeitet werden.</p>
 *
 * <p>Dies ist ein Prototyp mit lokalem Verzeichnis. Eine Netz-Registry wäre eine eigene Schicht
 * über dieser Prüfung.</p>
 */
public final class PlatformModuleRegistry {

    /** Dateiendung eines Deskriptors. */
    public static final String MODULE_SUFFIX = ".pmod";

    /** Dateiendung der Signatur zu einem Deskriptor. */
    public static final String SIGNATURE_SUFFIX = ".sig";

    private static final String ALGORITHM = "Ed25519";

    private final Path directory;
    private final PublicKey trustedKey;

    /**
     * Erzeugt eine Registry über einem Verzeichnis.
     *
     * @param directory  Verzeichnis mit den Modul- und Signaturdateien
     * @param trustedKey öffentlicher Ed25519-Schlüssel des Registry-Betreibers
     */
    public PlatformModuleRegistry(Path directory, PublicKey trustedKey) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.trustedKey = Objects.requireNonNull(trustedKey, "trustedKey");
    }

    /**
     * Lädt ein Modul und prüft zuerst seine Signatur.
     *
     * @param moduleId Kennung des Moduls, zugleich Dateiname ohne Endung
     * @return Ergebnis mit Deskriptor bei Annahme oder Ablehnungsgrund
     * @throws IOException wenn vorhandene Dateien nicht gelesen werden können
     */
    public Result load(String moduleId) throws IOException {
        if (!PlatformModuleDescriptor.isValidId(moduleId)) {
            return Result.rejected("Ungültige Modul-ID");
        }
        Path module = directory.resolve(moduleId + MODULE_SUFFIX);
        Path signature = directory.resolve(moduleId + MODULE_SUFFIX + SIGNATURE_SUFFIX);
        if (!Files.isRegularFile(module)) {
            return Result.rejected("Modul fehlt");
        }
        if (!Files.isRegularFile(signature)) {
            return Result.rejected("Signatur fehlt");
        }
        byte[] content = Files.readAllBytes(module);
        byte[] sig;
        try {
            sig = Base64.getDecoder().decode(Files.readString(signature, StandardCharsets.UTF_8).strip());
        } catch (IllegalArgumentException unreadable) {
            return Result.rejected("Signatur nicht lesbar");
        }
        if (!verify(content, sig)) {
            return Result.rejected("Signatur ungültig");
        }
        PlatformModuleDescriptor descriptor;
        try {
            descriptor = PlatformModuleDescriptor.parse(new String(content, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException invalid) {
            return Result.rejected("Deskriptor ungültig: " + invalid.getMessage());
        }
        if (!descriptor.id().equals(moduleId)) {
            return Result.rejected("Modul-ID passt nicht zum Dateinamen");
        }
        return new Result(descriptor, null);
    }

    /**
     * Signiert Deskriptorbytes mit Ed25519; für den Herausgeber der Registry gedacht.
     *
     * @param content Dateiinhalt des Deskriptors
     * @param key     privater Ed25519-Schlüssel
     * @return Base64-kodierte Signatur für die {@code .sig}-Datei
     * @throws GeneralSecurityException wenn der Algorithmus nicht verfügbar ist
     */
    public static String sign(byte[] content, PrivateKey key) throws GeneralSecurityException {
        Signature signer = Signature.getInstance(ALGORITHM);
        signer.initSign(key);
        signer.update(content);
        return Base64.getEncoder().encodeToString(signer.sign());
    }

    private boolean verify(byte[] content, byte[] sig) {
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(trustedKey);
            verifier.update(content);
            return verifier.verify(sig);
        } catch (GeneralSecurityException failed) {
            return false;
        }
    }

    /**
     * Ergebnis eines Ladeversuchs.
     *
     * @param descriptor Deskriptor, wenn das Modul angenommen wurde; sonst {@code null}
     * @param rejection  Ablehnungsgrund, wenn das Modul abgewiesen wurde; sonst {@code null}
     */
    public record Result(PlatformModuleDescriptor descriptor, String rejection) {

        /**
         * Gibt an, ob das Modul angenommen wurde.
         *
         * @return {@code true} bei gültiger Signatur und gültigem Deskriptor
         */
        public boolean accepted() {
            return rejection == null;
        }

        private static Result rejected(String reason) {
            return new Result(null, reason);
        }
    }
}
