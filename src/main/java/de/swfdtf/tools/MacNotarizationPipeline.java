package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Codesign-, Notarisierungs- und Staple-Pipeline für macOS-{@code .app}-Bundles ({@code #2831}).
 *
 * <p>Reihenfolge von innen nach außen: {@code .dylib}/{@code .jnilib}-Einträge in JARs (LWJGL-Natives) signieren
 * und zurückschreiben, lose Mach-O-Dateien und eingebettete Bundles signieren, zuletzt das {@code .app} selbst
 * (Hardened Runtime + JVM-Entitlements), verifizieren, per {@code notarytool submit --wait} einreichen, Ticket
 * stapeln und mit {@code spctl --assess} prüfen. Zugangsdaten liegen ausschließlich im Schlüsselbund
 * ({@code notarytool store-credentials}); übergeben wird nur der Profilname. Aufruf:
 * {@code ./gradlew notarizeMac} mit {@value #IDENTITY_ENV} und {@value #PROFILE_ENV}.</p>
 */
public final class MacNotarizationPipeline {

    /** Umgebungsvariable mit der „Developer ID Application“-Identität. */
    public static final String IDENTITY_ENV = "KAGAYAKI_SIGN_IDENTITY";

    /** Umgebungsvariable mit dem {@code notarytool}-Schlüsselbundprofil. */
    public static final String PROFILE_ENV = "KAGAYAKI_NOTARY_PROFILE";

    /** Entitlements, die eine JVM unter Hardened Runtime benötigt. */
    public static final String ENTITLEMENTS = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
            <plist version="1.0">
            <dict>
                <key>com.apple.security.cs.allow-jit</key><true/>
                <key>com.apple.security.cs.allow-unsigned-executable-memory</key><true/>
                <key>com.apple.security.cs.disable-library-validation</key><true/>
            </dict>
            </plist>
            """;

    private static final long MAX_NATIVE = 256L << 20;

    /** Führt externe Kommandos aus. */
    @FunctionalInterface
    public interface CommandRunner {
        /**
         * Führt ein Kommando aus.
         *
         * @param command Programm und Argumente
         * @return Ergebnis
         * @throws IOException wenn das Programm nicht startet oder nicht rechtzeitig endet
         */
        Result run(List<String> command) throws IOException;
    }

    /**
     * Ergebnis eines Kommandos.
     *
     * @param exitCode Exit-Code
     * @param output   Ausgabe (stdout und stderr)
     */
    public record Result(int exitCode, String output) {
    }

    private final CommandRunner runner;
    private final String identity;

    /**
     * Erzeugt die Pipeline.
     *
     * @param runner   Kommando-Ausführung, z. B. {@link #processRunner()}
     * @param identity Signier-Identität; {@code "-"} signiert ad hoc (nur für Tests, nicht notarisierbar)
     */
    public MacNotarizationPipeline(CommandRunner runner, String identity) {
        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException("Signier-Identität fehlt (" + IDENTITY_ENV + ")");
        }
        this.runner = runner;
        this.identity = identity;
    }

    /**
     * Liefert die Standard-Ausführung über {@link ProcessBuilder} (Zeitlimit 60 Minuten).
     *
     * @return Runner
     */
    public static CommandRunner processRunner() {
        return command -> {
            Path log = Files.createTempFile("kagayaki-cmd", ".log");
            Process process = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(log.toFile()).start();
            try {
                if (!process.waitFor(60, TimeUnit.MINUTES)) {
                    throw new IOException("Zeitlimit: " + command.get(0));
                }
                return new Result(process.exitValue(),
                        new String(Files.readAllBytes(log), StandardCharsets.UTF_8));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IOException("Unterbrochen: " + command.get(0), ex);
            } finally {
                process.destroyForcibly();
                Files.deleteIfExists(log);
            }
        };
    }

    /**
     * Signiert das Bundle rekursiv und verifiziert die Signatur.
     *
     * @param app {@code .app}-Verzeichnis
     * @throws IOException wenn ein Schritt fehlschlägt
     */
    public void sign(Path app) throws IOException {
        if (!Files.isDirectory(app) || !app.getFileName().toString().endsWith(".app")) {
            throw new IOException("Kein .app-Bundle: " + app);
        }
        Path entitlements = Files.createTempFile("kagayaki", ".entitlements");
        try {
            Files.writeString(entitlements, ENTITLEMENTS);
            List<Path> jars = new ArrayList<>();
            List<Path> nested = new ArrayList<>();
            Files.walkFileTree(app, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (!attrs.isRegularFile()) {
                        return FileVisitResult.CONTINUE;
                    }
                    if (file.getFileName().toString().endsWith(".jar")) {
                        jars.add(file);
                    } else if (isMachO(file)) {
                        nested.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
                    String name = dir.getFileName().toString();
                    if (!dir.equals(app) && (name.endsWith(".app") || name.endsWith(".framework")
                            || name.endsWith(".runtime") || name.endsWith(".plugin"))
                            && Files.exists(dir.resolve("Contents/Info.plist"), LinkOption.NOFOLLOW_LINKS)) {
                        nested.add(dir);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            for (Path jar : jars) {
                signNativesInJar(jar, entitlements);
            }
            nested.sort(Comparator.comparingInt(Path::getNameCount).reversed());
            for (Path item : nested) {
                codesign(item, entitlements);
            }
            codesign(app, entitlements);
            require(List.of("codesign", "--verify", "--deep", "--strict", app.toString()));
        } finally {
            Files.deleteIfExists(entitlements);
        }
    }

    /**
     * Reicht das signierte Bundle zur Notarisierung ein, stapelt das Ticket und prüft es mit Gatekeeper.
     *
     * @param app             signiertes {@code .app}
     * @param keychainProfile Profilname aus {@code notarytool store-credentials}
     * @return Ausgabe von {@code spctl}
     * @throws IOException wenn Apple die Einreichung nicht akzeptiert oder ein Schritt fehlschlägt
     */
    public String notarize(Path app, String keychainProfile) throws IOException {
        if (identity.equals("-") || keychainProfile == null || keychainProfile.isBlank()) {
            throw new IOException("Notarisierung braucht Developer-ID-Identität und Profil (" + PROFILE_ENV + ")");
        }
        Path work = Files.createTempDirectory("kagayaki-notary");
        Path zip = work.resolve("upload.zip");
        try {
            require(List.of("ditto", "-c", "-k", "--keepParent", app.toString(), zip.toString()));
            String status = require(List.of("xcrun", "notarytool", "submit", zip.toString(), "--keychain-profile",
                    keychainProfile, "--wait"));
            // notarytool endet auch bei Ablehnung mit 0.
            if (!status.contains("status: Accepted")) {
                throw new IOException("Notarisierung abgelehnt:\n" + status);
            }
            require(List.of("xcrun", "stapler", "staple", app.toString()));
            return require(List.of("spctl", "--assess", "--type", "execute", "--verbose", app.toString()));
        } finally {
            Files.deleteIfExists(zip);
            Files.deleteIfExists(work);
        }
    }

    private void codesign(Path target, Path entitlements) throws IOException {
        require(List.of("codesign", "--force", identity.equals("-") ? "--timestamp=none" : "--timestamp",
                "--options", "runtime", "--entitlements", entitlements.toString(), "--sign", identity,
                target.toString()));
    }

    private String require(List<String> command) throws IOException {
        Result result = runner.run(command);
        if (result.exitCode() != 0) {
            throw new IOException(String.join(" ", command) + " → Exit " + result.exitCode() + "\n"
                    + result.output());
        }
        return result.output();
    }

    private static boolean isMachO(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(8);
            if (head.length < 8) {
                return false;
            }
            int magic = java.nio.ByteBuffer.wrap(head).getInt();
            int second = java.nio.ByteBuffer.wrap(head, 4, 4).getInt();
            // Thin (32/64 Bit, beide Byte-Reihenfolgen) oder Fat; 0xCAFEBABE teilt sich die Magic mit .class.
            return magic == 0xFEEDFACE || magic == 0xFEEDFACF || magic == 0xCEFAEDFE || magic == 0xCFFAEDFE
                    || magic == 0xCAFEBABE && second > 0 && second < 20;
        }
    }

    private void signNativesInJar(Path jar, Path entitlements) throws IOException {
        Path work = Files.createTempDirectory("kagayaki-jar");
        Path rebuilt = work.resolve("rebuilt.jar");
        try {
            boolean changed = false;
            int index = 0;
            try (ZipInputStream in = new ZipInputStream(Files.newInputStream(jar));
                 OutputStream raw = Files.newOutputStream(rebuilt);
                 ZipOutputStream out = new ZipOutputStream(raw)) {
                ZipEntry entry;
                while ((entry = in.getNextEntry()) != null) {
                    ZipEntry copy = new ZipEntry(entry.getName());
                    copy.setTime(entry.getTime());
                    out.putNextEntry(copy);
                    if (entry.getName().endsWith(".dylib") || entry.getName().endsWith(".jnilib")) {
                        // Eigener Temp-Name: Eintragsnamen sind nicht vertrauenswürdig (Zip-Slip).
                        Path lib = work.resolve("native" + index++ + ".dylib");
                        byte[] data = in.readNBytes((int) MAX_NATIVE);
                        if (in.read() != -1) {
                            throw new IOException("Native Bibliothek zu groß: " + entry.getName());
                        }
                        Files.write(lib, data);
                        codesign(lib, entitlements);
                        Files.copy(lib, out);
                        Files.delete(lib);
                        changed = true;
                    } else {
                        in.transferTo(out);
                    }
                    out.closeEntry();
                }
            }
            if (changed) {
                Files.move(rebuilt, jar, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            try (var files = Files.list(work)) {
                for (Path file : files.toList()) {
                    Files.delete(file);
                }
            }
            Files.delete(work);
        }
    }

    /**
     * Kommandozeile: {@code <App.app>}; Identität und Profil aus der Umgebung.
     *
     * @param args Pfad zum Bundle
     * @throws IOException wenn ein Schritt fehlschlägt
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Aufruf: MacNotarizationPipeline <App.app>");
        }
        MacNotarizationPipeline pipeline = new MacNotarizationPipeline(processRunner(), System.getenv(IDENTITY_ENV));
        Path app = Path.of(args[0]).toAbsolutePath();
        pipeline.sign(app);
        System.out.println(pipeline.notarize(app, System.getenv(PROFILE_ENV)));
    }
}
