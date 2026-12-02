package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * Lokaler Schlüsseltresor ({@code #2240}): leitet Master-Schlüssel per {@link Argon2id} aus einer Passphrase ab
 * oder bindet sie an den Plattform-Schlüsselbund (macOS Keychain, Windows DPAPI, Linux Secret Service).
 *
 * <p>Ableitungen laufen immer auf dem eigenen Worker-Thread {@value #WORKER_THREAD_NAME}, nie auf dem
 * Render-Thread; {@link #deriveBlocking(char[], byte[])} verweigert den mit {@link #bindRenderThread(Thread)}
 * registrierten Thread. Im Headless-CI ({@code CI}, {@code GITHUB_ACTIONS}, {@code KAGAYAKI_TEST_KEYRING}) oder
 * ohne verfügbaren OS-Schlüsselbund wählt {@link #detectKeyring} den flüchtigen {@link TestKeyring}.</p>
 */
public final class KeyDerivationVault implements AutoCloseable {

    /** Standardkosten laut Ziel: {@code t=3, m=65536 KiB, p=1}, 32-Byte-Schlüssel. */
    public static final Argon2id.Params DEFAULT_PARAMS = new Argon2id.Params(3, 65_536, 1, 32);

    /** Dienstname im Schlüsselbund. */
    public static final String SERVICE = "KAGAYAKI";

    /** Name des Ableitungs-Threads. */
    public static final String WORKER_THREAD_NAME = "kagayaki-kdf";

    private static final int MASTER_KEY_LENGTH = 32;

    /** Speicher für Master-Schlüssel. */
    public interface Keyring {

        /**
         * Name des Backends (Diagnose).
         *
         * @return Backend-Name
         */
        String name();

        /**
         * Ob es sich um den flüchtigen Test-Schlüsselbund handelt.
         *
         * @return {@code true} für {@link TestKeyring}
         */
        default boolean isTestKeyring() {
            return false;
        }

        /**
         * Lädt ein Geheimnis.
         *
         * @param service Dienst
         * @param account Konto
         * @return Geheimnis, falls vorhanden
         * @throws IOException bei Backend-Fehlern
         */
        Optional<byte[]> load(String service, String account) throws IOException;

        /**
         * Speichert (oder ersetzt) ein Geheimnis.
         *
         * @param service Dienst
         * @param account Konto
         * @param secret  Geheimnis
         * @throws IOException bei Backend-Fehlern
         */
        void store(String service, String account, byte[] secret) throws IOException;
    }

    /** Flüchtiger In-Memory-Schlüsselbund für Headless-CI und Tests. */
    public static final class TestKeyring implements Keyring {

        private final Map<String, byte[]> secrets = new ConcurrentHashMap<>();
        private final String reason;

        /**
         * Erzeugt einen leeren Test-Schlüsselbund.
         *
         * @param reason Grund der Auswahl (Diagnose)
         */
        public TestKeyring(String reason) {
            this.reason = reason;
        }

        /**
         * Grund, aus dem dieser Schlüsselbund gewählt wurde.
         *
         * @return Grund
         */
        public String reason() {
            return reason;
        }

        @Override
        public String name() {
            return "test-keyring";
        }

        @Override
        public boolean isTestKeyring() {
            return true;
        }

        @Override
        public Optional<byte[]> load(String service, String account) {
            byte[] secret = secrets.get(service + '\u0000' + account);
            return Optional.ofNullable(secret == null ? null : secret.clone());
        }

        @Override
        public void store(String service, String account, byte[] secret) {
            secrets.put(service + '\u0000' + account, secret.clone());
        }
    }

    /** Unterstützte Plattform-Schlüsselbunde. */
    public enum Platform {
        /** macOS Keychain über {@code security}. */
        MACOS,
        /** Windows DPAPI ({@code CurrentUser}) über PowerShell, Blob im Benutzerprofil. */
        WINDOWS,
        /** Linux Secret Service über {@code secret-tool}. */
        LINUX
    }

    /**
     * Schlüsselbund des Betriebssystems über dessen Kommandozeilenwerkzeug. Geheimnisse werden Base64-kodiert
     * übertragen; unter macOS steht das Geheimnis kurz in der Argumentliste von {@code security}.
     */
    public static final class OsKeyring implements Keyring {

        private static final String DPAPI_FILE_ENV = "KAGAYAKI_DPAPI_FILE";
        private static final int MAC_ITEM_NOT_FOUND = 44;

        private final Platform platform;
        private final Path dpapiDirectory;

        /**
         * Erzeugt das Backend.
         *
         * @param platform       Plattform
         * @param dpapiDirectory Ablageverzeichnis der DPAPI-Blobs (nur Windows, sonst ignoriert)
         */
        public OsKeyring(Platform platform, Path dpapiDirectory) {
            this.platform = platform;
            this.dpapiDirectory = dpapiDirectory;
        }

        /**
         * Plattform dieses Backends.
         *
         * @return Plattform
         */
        public Platform platform() {
            return platform;
        }

        @Override
        public String name() {
            return "os-keyring-" + platform.name().toLowerCase(Locale.ROOT);
        }

        /**
         * Kommandozeile zum Lesen eines Geheimnisses.
         *
         * @param service Dienst
         * @param account Konto
         * @return Kommando und Argumente
         */
        public List<String> loadCommand(String service, String account) {
            return switch (platform) {
                case MACOS -> List.of("security", "find-generic-password", "-s", service, "-a", account, "-w");
                case LINUX -> List.of("secret-tool", "lookup", "service", service, "account", account);
                case WINDOWS -> List.of("powershell", "-NoProfile", "-NonInteractive", "-Command",
                        "Add-Type -AssemblyName System.Security; $b=[IO.File]::ReadAllBytes($env:" + DPAPI_FILE_ENV
                                + "); [Convert]::ToBase64String([Security.Cryptography.ProtectedData]::Unprotect("
                                + "$b,$null,'CurrentUser'))");
            };
        }

        /**
         * Kommandozeile zum Speichern eines Geheimnisses (unter Linux/Windows kommt das Geheimnis über stdin).
         *
         * @param service      Dienst
         * @param account      Konto
         * @param secretBase64 Base64-Geheimnis (nur macOS in der Argumentliste)
         * @return Kommando und Argumente
         */
        public List<String> storeCommand(String service, String account, String secretBase64) {
            return switch (platform) {
                case MACOS -> List.of("security", "add-generic-password", "-U", "-s", service, "-a", account,
                        "-w", secretBase64);
                case LINUX -> List.of("secret-tool", "store", "--label=" + service + " " + account,
                        "service", service, "account", account);
                case WINDOWS -> List.of("powershell", "-NoProfile", "-NonInteractive", "-Command",
                        "$s=[Console]::In.ReadToEnd().Trim(); Add-Type -AssemblyName System.Security; "
                                + "$b=[Security.Cryptography.ProtectedData]::Protect([Convert]::FromBase64String($s),"
                                + "$null,'CurrentUser'); [IO.File]::WriteAllBytes($env:" + DPAPI_FILE_ENV + ",$b)");
            };
        }

        @Override
        public Optional<byte[]> load(String service, String account) throws IOException {
            Path dpapiFile = dpapiFile(service, account);
            if (platform == Platform.WINDOWS && !Files.exists(dpapiFile)) {
                return Optional.empty();
            }
            Result result = run(loadCommand(service, account), null, dpapiFile);
            if (result.exitCode() != 0) {
                if (platform == Platform.MACOS && result.exitCode() != MAC_ITEM_NOT_FOUND) {
                    throw new IOException(name() + " lookup failed with exit code " + result.exitCode());
                }
                return Optional.empty();
            }
            String out = result.stdout().trim();
            return out.isEmpty() ? Optional.empty() : Optional.of(Base64.getDecoder().decode(out));
        }

        @Override
        public void store(String service, String account, byte[] secret) throws IOException {
            String encoded = Base64.getEncoder().encodeToString(secret);
            Path dpapiFile = dpapiFile(service, account);
            if (platform == Platform.WINDOWS) {
                Files.createDirectories(dpapiFile.getParent());
            }
            String stdin = platform == Platform.MACOS ? null : encoded;
            Result result = run(storeCommand(service, account, encoded), stdin, dpapiFile);
            if (result.exitCode() != 0) {
                throw new IOException(name() + " store failed with exit code " + result.exitCode());
            }
        }

        private Path dpapiFile(String service, String account) {
            String safe = (service + "_" + account).replaceAll("[^A-Za-z0-9._-]", "_");
            return dpapiDirectory.resolve(safe + ".dpapi");
        }

        private record Result(int exitCode, String stdout) {
        }

        private static Result run(List<String> command, String stdin, Path dpapiFile) throws IOException {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.environment().put(DPAPI_FILE_ENV, dpapiFile.toString());
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process process = builder.start();
            try (OutputStream in = process.getOutputStream()) {
                if (stdin != null) {
                    in.write(stdin.getBytes(StandardCharsets.UTF_8));
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream stdout = process.getInputStream()) {
                stdout.transferTo(out);
            }
            try {
                if (!process.waitFor(30, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    throw new IOException("keyring command timed out: " + command.get(0));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
                throw new IOException("interrupted", e);
            }
            return new Result(process.exitValue(), out.toString(StandardCharsets.UTF_8));
        }
    }

    private final Keyring keyring;
    private final Argon2id.Params params;
    private final ExecutorService worker;
    private final SecureRandom random = new SecureRandom();
    private volatile Thread renderThread;

    /**
     * Erzeugt einen Tresor.
     *
     * @param keyring Schlüsselbund-Backend
     * @param params  Argon2id-Kosten
     */
    public KeyDerivationVault(Keyring keyring, Argon2id.Params params) {
        this.keyring = keyring;
        this.params = params;
        this.worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, WORKER_THREAD_NAME);
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Tresor mit {@link #DEFAULT_PARAMS} und automatisch gewähltem Schlüsselbund der laufenden Umgebung.
     *
     * @return Tresor
     */
    public static KeyDerivationVault createDefault() {
        Keyring keyring = detectKeyring(System.getenv(), System.getProperty("os.name", ""),
                KeyDerivationVault::isOnPath);
        return new KeyDerivationVault(keyring, DEFAULT_PARAMS);
    }

    /**
     * Wählt das Schlüsselbund-Backend: Headless-CI → {@link TestKeyring}; sonst der OS-Schlüsselbund, sofern das
     * Werkzeug (und unter Linux eine D-Bus-Sitzung) verfügbar ist; andernfalls ebenfalls {@link TestKeyring}.
     *
     * @param env              Umgebungsvariablen
     * @param osName           Wert von {@code os.name}
     * @param commandAvailable prüft, ob ein Kommando im {@code PATH} liegt
     * @return gewähltes Backend
     */
    public static Keyring detectKeyring(Map<String, String> env, String osName, Predicate<String> commandAvailable) {
        for (String flag : List.of("KAGAYAKI_TEST_KEYRING", "CI", "GITHUB_ACTIONS")) {
            String value = env.get(flag);
            if (value != null && !value.isBlank() && !"false".equalsIgnoreCase(value.trim())) {
                return new TestKeyring("headless CI (" + flag + ")");
            }
        }
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("mac") && commandAvailable.test("security")) {
            return new OsKeyring(Platform.MACOS, Path.of("."));
        }
        if (os.contains("win") && commandAvailable.test("powershell")) {
            String appData = env.getOrDefault("APPDATA", System.getProperty("user.home", "."));
            return new OsKeyring(Platform.WINDOWS, Path.of(appData, "KAGAYAKI", "keyring"));
        }
        String dbus = env.get("DBUS_SESSION_BUS_ADDRESS");
        if ((os.contains("linux") || os.contains("bsd")) && dbus != null && !dbus.isBlank()
                && commandAvailable.test("secret-tool")) {
            return new OsKeyring(Platform.LINUX, Path.of("."));
        }
        return new TestKeyring("no OS keychain available on " + osName);
    }

    private static boolean isOnPath(String command) {
        String path = System.getenv("PATH");
        if (path == null) {
            return false;
        }
        for (String dir : path.split(File.pathSeparator)) {
            if (dir.isEmpty()) {
                continue;
            }
            Path base = Path.of(dir);
            if (Files.isExecutable(base.resolve(command)) || Files.isExecutable(base.resolve(command + ".exe"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Aktives Schlüsselbund-Backend.
     *
     * @return Backend
     */
    public Keyring keyring() {
        return keyring;
    }

    /**
     * Argon2id-Kosten dieses Tresors.
     *
     * @return Parameter
     */
    public Argon2id.Params params() {
        return params;
    }

    /**
     * Registriert den Render-Thread, auf dem keine Ableitung laufen darf.
     *
     * @param thread Render-Thread
     */
    public void bindRenderThread(Thread thread) {
        this.renderThread = thread;
    }

    /**
     * Leitet asynchron auf dem Worker-Thread einen Schlüssel aus einer Passphrase ab. Die Passphrase wird kopiert;
     * der Aufrufer darf sein Array danach löschen.
     *
     * @param passphrase Passphrase
     * @param salt       Salt (≥ 8 Bytes)
     * @return Zukunft mit dem 32-Byte-Schlüssel (bzw. {@code params.tagLength()})
     */
    public CompletableFuture<byte[]> deriveFromPassphrase(char[] passphrase, byte[] salt) {
        byte[] password = toUtf8(passphrase);
        byte[] saltCopy = salt.clone();
        return CompletableFuture.supplyAsync(() -> {
            try {
                return Argon2id.hash(password, saltCopy, params);
            } finally {
                Arrays.fill(password, (byte) 0);
            }
        }, worker);
    }

    /**
     * Synchrone Ableitung für Worker-/Lade-Threads.
     *
     * @param passphrase Passphrase
     * @param salt       Salt
     * @return Schlüssel
     * @throws IllegalStateException auf dem registrierten Render-Thread
     */
    public byte[] deriveBlocking(char[] passphrase, byte[] salt) {
        if (Thread.currentThread() == renderThread) {
            throw new IllegalStateException("Argon2id key derivation must not run on the render thread");
        }
        byte[] password = toUtf8(passphrase);
        try {
            return Argon2id.hash(password, salt, params);
        } finally {
            Arrays.fill(password, (byte) 0);
        }
    }

    /**
     * Lädt asynchron den plattformgebundenen Master-Schlüssel eines Kontos aus dem Schlüsselbund oder legt einen
     * neuen 32-Byte-Zufallsschlüssel an.
     *
     * @param account Konto (z. B. Profil-ID)
     * @return Zukunft mit dem Master-Schlüssel
     */
    public CompletableFuture<byte[]> platformMasterKey(String account) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Optional<byte[]> existing = keyring.load(SERVICE, account);
                if (existing.isPresent()) {
                    return existing.get();
                }
                byte[] key = new byte[MASTER_KEY_LENGTH];
                random.nextBytes(key);
                keyring.store(SERVICE, account, key);
                return key;
            } catch (IOException e) {
                throw new IllegalStateException("keyring " + keyring.name() + " failed", e);
            }
        }, worker);
    }

    private static byte[] toUtf8(char[] passphrase) {
        ByteBuffer encoded = StandardCharsets.UTF_8.encode(CharBuffer.wrap(passphrase));
        byte[] bytes = new byte[encoded.remaining()];
        encoded.get(bytes);
        if (encoded.hasArray()) {
            Arrays.fill(encoded.array(), (byte) 0);
        }
        return bytes;
    }

    /** Beendet den Worker-Thread. */
    @Override
    public void close() {
        worker.shutdownNow();
    }
}
