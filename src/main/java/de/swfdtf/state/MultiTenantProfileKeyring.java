package de.swfdtf.state;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;

/** Separate salt and key per local player profile below one save directory ({@code #2343}). */
public final class MultiTenantProfileKeyring {

    private static final int SALT_LENGTH = 16;

    private final Path root;
    private final Argon2id.Params params;

    /**
     * Opens the keyring.
     *
     * @param root   save directory
     * @param params cost of the key derivation
     */
    public MultiTenantProfileKeyring(Path root, Argon2id.Params params) {
        this.root = root;
        this.params = params;
    }

    /**
     * Derives the key of a profile and creates its salt on first use. Nothing secret is stored.
     *
     * @param profile  plain profile name
     * @param password secret of this profile
     * @return 32 byte key
     * @throws IOException on file errors
     */
    public byte[] key(String profile, String password) throws IOException {
        if (!profile.matches("[\\p{L}\\p{N} _-]{1,64}")) {
            throw new IllegalArgumentException("invalid profile name");
        }
        Path file = Files.createDirectories(root.resolve(profile)).resolve("key.salt");
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        try {
            Files.write(file, salt, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException exists) {
            salt = Files.readAllBytes(file);
        }
        byte[] secret = password.getBytes(StandardCharsets.UTF_8);
        try {
            return Arrays.copyOf(Argon2id.hash(secret, salt, params), XChaCha20Poly1305.KEY_LENGTH);
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }
}
