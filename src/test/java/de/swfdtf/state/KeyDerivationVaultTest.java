package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #2240}: Argon2id-Ableitung ({@code t=3, m=65536 KiB}) außerhalb des Render-Threads, Test-Keyring im
 * Headless-CI.
 */
class KeyDerivationVaultTest {

    private static final HexFormat HEX = HexFormat.of();

    @Test
    void blake2bMatchesRfc7693Vectors() {
        assertEquals("ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d1"
                + "7d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923",
                HEX.formatHex(Blake2b.hash(64, "abc".getBytes(StandardCharsets.US_ASCII))));
        assertEquals("786a02f742015903c6c6fd852552d272912f4740e15847618a86e217f71f5419"
                + "d25e1031afee585313896444934eb04b903a685b1448b755d56f701afe9be2ce",
                HEX.formatHex(Blake2b.hash(64, new byte[0])));
    }

    @Test
    void argon2idMatchesRfc9106TestVector() {
        byte[] password = filled(32, 0x01);
        byte[] salt = filled(16, 0x02);
        byte[] secret = filled(8, 0x03);
        byte[] ad = filled(12, 0x04);
        byte[] tag = Argon2id.hash(password, salt, secret, ad, new Argon2id.Params(3, 32, 4, 32));
        assertEquals("0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659", HEX.formatHex(tag));
    }

    @Test
    void headlessCiFallsBackToTestKeyring() {
        for (String flag : List.of("CI", "GITHUB_ACTIONS", "KAGAYAKI_TEST_KEYRING")) {
            KeyDerivationVault.Keyring keyring = KeyDerivationVault.detectKeyring(
                    Map.of(flag, "true"), "Mac OS X", cmd -> true);
            assertTrue(keyring.isTestKeyring(), flag);
            assertTrue(((KeyDerivationVault.TestKeyring) keyring).reason().contains(flag));
        }
        // Linux ohne D-Bus-Sitzung (typischer Headless-Container): kein Secret Service → Test-Keyring.
        assertTrue(KeyDerivationVault.detectKeyring(Map.of(), "Linux", cmd -> true).isTestKeyring());
        // Werkzeug fehlt → Test-Keyring statt Fehler.
        assertTrue(KeyDerivationVault.detectKeyring(Map.of(), "Mac OS X", cmd -> false).isTestKeyring());
        assertTrue(KeyDerivationVault.detectKeyring(Map.of("CI", "false"), "Mac OS X", cmd -> false)
                .isTestKeyring());
    }

    @Test
    void desktopSessionsBindToOsKeychains() {
        KeyDerivationVault.Keyring mac = KeyDerivationVault.detectKeyring(Map.of(), "Mac OS X",
                "security"::equals);
        assertEquals(KeyDerivationVault.Platform.MACOS, ((KeyDerivationVault.OsKeyring) mac).platform());
        KeyDerivationVault.Keyring win = KeyDerivationVault.detectKeyring(Map.of("APPDATA", "C:/Users/a/AppData"),
                "Windows 11", "powershell"::equals);
        assertEquals(KeyDerivationVault.Platform.WINDOWS, ((KeyDerivationVault.OsKeyring) win).platform());
        KeyDerivationVault.Keyring linux = KeyDerivationVault.detectKeyring(
                Map.of("DBUS_SESSION_BUS_ADDRESS", "unix:path=/run/user/1000/bus"), "Linux", "secret-tool"::equals);
        assertEquals(KeyDerivationVault.Platform.LINUX, ((KeyDerivationVault.OsKeyring) linux).platform());

        KeyDerivationVault.OsKeyring macKeyring = (KeyDerivationVault.OsKeyring) mac;
        assertEquals(List.of("security", "find-generic-password", "-s", "KAGAYAKI", "-a", "p1", "-w"),
                macKeyring.loadCommand("KAGAYAKI", "p1"));
        List<String> linuxStore = ((KeyDerivationVault.OsKeyring) linux).storeCommand("KAGAYAKI", "p1", "QUJD");
        assertEquals("secret-tool", linuxStore.get(0));
        assertFalse(linuxStore.contains("QUJD"), "Secret Service erhält das Geheimnis über stdin");
        List<String> winLoad = ((KeyDerivationVault.OsKeyring) win).loadCommand("KAGAYAKI", "p1");
        assertTrue(winLoad.get(winLoad.size() - 1).contains("ProtectedData]::Unprotect"));
    }

    @Test
    void fullCostDerivationRunsOffTheRenderThread() throws Exception {
        KeyDerivationVault.Keyring keyring = KeyDerivationVault.detectKeyring(Map.of("CI", "true"),
                System.getProperty("os.name"), cmd -> true);
        assertInstanceOf(KeyDerivationVault.TestKeyring.class, keyring);
        try (KeyDerivationVault vault = new KeyDerivationVault(keyring, KeyDerivationVault.DEFAULT_PARAMS)) {
            assertEquals(3, vault.params().iterations());
            assertEquals(65_536, vault.params().memoryKiB());
            Thread renderThread = Thread.currentThread();
            vault.bindRenderThread(renderThread);
            byte[] salt = filled(16, 0x5A);
            char[] passphrase = "schneewittchen-spiegel".toCharArray();
            AtomicReference<Thread> worker = new AtomicReference<>();

            long t0 = System.nanoTime();
            CompletableFuture<byte[]> future = vault.deriveFromPassphrase(passphrase, salt)
                    .whenComplete((k, e) -> worker.compareAndSet(null, Thread.currentThread()));
            Arrays.fill(passphrase, '\0');
            // Der Render-Thread rendert weiter, während der Worker ableitet.
            long frames = 0;
            while (!future.isDone()) {
                frames++;
                Thread.onSpinWait();
            }
            byte[] key = future.get(60, TimeUnit.SECONDS);
            long millis = (System.nanoTime() - t0) / 1_000_000;
            System.out.printf("Argon2id t=3 m=65536 KiB p=1: %d ms, Render-Thread-Frames währenddessen: %d%n",
                    millis, frames);

            assertEquals(32, key.length);
            assertTrue(frames > 0);
            assertEquals(KeyDerivationVault.WORKER_THREAD_NAME, worker.get().getName());
            assertNotEquals(renderThread, worker.get());
            assertThrows(IllegalStateException.class,
                    () -> vault.deriveBlocking("x".toCharArray(), salt));
        }
    }

    @Test
    void platformMasterKeyIsCreatedOnceInTheTestKeyring() throws Exception {
        KeyDerivationVault.TestKeyring keyring = new KeyDerivationVault.TestKeyring("test");
        try (KeyDerivationVault vault = new KeyDerivationVault(keyring, new Argon2id.Params(1, 64, 1, 32))) {
            byte[] first = vault.platformMasterKey("profile-1").get(10, TimeUnit.SECONDS);
            byte[] again = vault.platformMasterKey("profile-1").get(10, TimeUnit.SECONDS);
            byte[] other = vault.platformMasterKey("profile-2").get(10, TimeUnit.SECONDS);
            assertEquals(32, first.length);
            assertArrayEquals(first, again);
            assertFalse(Arrays.equals(first, other));
            assertArrayEquals(first, keyring.load(KeyDerivationVault.SERVICE, "profile-1").orElseThrow());
        }
    }

    private static byte[] filled(int length, int value) {
        byte[] b = new byte[length];
        Arrays.fill(b, (byte) value);
        return b;
    }
}
