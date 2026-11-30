package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CycloneDX-SBOM mit Lizenzprüfung/Signatur und Reproducible-Build-Verifikation ({@code #3224}).
 */
class SbomAndReproducibleBuildTest {

    @TempDir
    Path work;

    private static List<Path> classpathJars() {
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .map(Path::of)
                .filter(p -> p.toString().contains("files-2.1"))
                .filter(p -> p.getFileName().toString().endsWith(".jar"))
                .toList();
    }

    private static List<CycloneDxSbomGenerator.Component> runtimeComponents() throws Exception {
        List<CycloneDxSbomGenerator.Component> result = new ArrayList<>();
        for (Path jar : classpathJars()) {
            String path = jar.toString().replace('\\', '/');
            if (path.contains("/org.lwjgl/") || path.contains("/org.joml/")
                    || path.contains("/com.google.code.gson/")) {
                result.add(CycloneDxSbomGenerator.fromCacheJar(jar));
            }
        }
        return result;
    }

    @Test
    void sbomCoversJvmLibrariesAndLwjglNativesIsDeterministicSignedAndLicenseClean() throws Exception {
        List<CycloneDxSbomGenerator.Component> components = runtimeComponents();
        assertTrue(components.stream().anyMatch(c -> c.group().equals("com.google.code.gson")), "Gson fehlt");
        assertTrue(components.stream().anyMatch(c -> c.name().equals("lwjgl") && c.classifier().isEmpty()));
        assertTrue(components.stream().anyMatch(CycloneDxSbomGenerator.Component::nativeLibrary),
                "LWJGL-Natives müssen erfasst sein: " + components);
        assertEquals(List.of(), CycloneDxSbomGenerator.LicensePolicy.permissive().violations(components));

        Instant ts = CycloneDxSbomGenerator.buildTimestamp("1764504000", Instant.now());
        String first = CycloneDxSbomGenerator.generate("kagayaki", "1.0.0", components, ts);
        List<CycloneDxSbomGenerator.Component> reversed = new ArrayList<>(components);
        Collections.reverse(reversed);
        String second = CycloneDxSbomGenerator.generate("kagayaki", "1.0.0", reversed, ts);
        assertEquals(first, second, "SBOM muss unabhängig von der Klassenpfad-Reihenfolge bit-identisch sein");
        assertTrue(first.contains("\"specVersion\": \"1.5\""));
        assertTrue(first.contains("\"timestamp\": \"2025-11-30T12:00:00Z\""));
        assertTrue(first.contains("?classifier=natives-"));

        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        String signed = CycloneDxSbomGenerator.generateSigned("kagayaki", "1.0.0", components, ts,
                keys.getPrivate(), keys.getPublic());
        assertTrue(CycloneDxSbomGenerator.verifySignature(signed, keys.getPublic()));
        String tampered = signed.replaceFirst("\"version\": \"3\\.3\\.6\"", "\"version\": \"3.3.7\"");
        assertFalse(tampered.equals(signed));
        assertFalse(CycloneDxSbomGenerator.verifySignature(tampered, keys.getPublic()));
        assertFalse(CycloneDxSbomGenerator.verifySignature(first, keys.getPublic()), "unsigniert");
    }

    @Test
    void licensePolicyFlagsUnknownAndCopyleftComponents() {
        List<CycloneDxSbomGenerator.Component> components = List.of(
                new CycloneDxSbomGenerator.Component("org.example", "gpl-lib", "1.0", "", "00", "GPL-3.0-only"),
                new CycloneDxSbomGenerator.Component("org.example", "mystery", "1.0", "", "00", null),
                new CycloneDxSbomGenerator.Component("org.joml", "joml", "1.10.8", "", "00", "MIT"));
        List<String> violations = CycloneDxSbomGenerator.LicensePolicy.permissive().violations(components);
        assertEquals(2, violations.size(), violations.toString());
    }

    @Test
    void twoIndependentBuildsProduceBitIdenticalJarSha256() throws Exception {
        Path a = build("build-a", FileTime.from(Instant.parse("2026-01-01T00:00:00Z")));
        Path b = build("build-b", FileTime.from(Instant.parse("2026-11-30T23:59:59Z")));
        ReproducibleBuildVerifier.Report report = ReproducibleBuildVerifier.compare(a, b);
        assertTrue(report.identical(), "Builds unterscheiden sich: " + report.differences());
        assertEquals(64, report.sha256A().length());

        Path naive = work.resolve("naive.jar");
        try (OutputStream out = Files.newOutputStream(naive); JarOutputStream jos = new JarOutputStream(out)) {
            JarEntry entry = new JarEntry("x.txt");
            entry.setTime(System.currentTimeMillis());
            jos.putNextEntry(entry);
            jos.write("x".getBytes(StandardCharsets.UTF_8));
            jos.closeEntry();
        }
        ReproducibleBuildVerifier.Report diff = ReproducibleBuildVerifier.compare(a, naive);
        assertFalse(diff.identical());
        assertFalse(diff.differences().isEmpty());
    }

    @Test
    void gradleBuildConfiguresReproducibleArchives() throws Exception {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("preserveFileTimestamps = false"));
        assertTrue(gradle.contains("reproducibleFileOrder = true"));
        assertTrue(gradle.contains("tasks.register('sbom'"));
    }

    /** Kompiliert die Pakete {@code math} und {@code core.api} frisch und packt sie reproduzierbar. */
    private Path build(String name, FileTime mtime) throws Exception {
        Path out = work.resolve(name + "-classes");
        Files.createDirectories(out);
        List<String> sources = new ArrayList<>();
        for (String pkg : List.of("src/main/java/de/swfdtf/math", "src/main/java/de/swfdtf/core/api")) {
            try (Stream<Path> files = Files.list(Path.of(pkg))) {
                files.filter(p -> p.toString().endsWith(".java")).sorted().forEach(p -> sources.add(p.toString()));
            }
        }
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        List<String> args = new ArrayList<>(List.of("-d", out.toString(), "--release", "21", "-encoding", "UTF-8",
                "-proc:none", "-nowarn"));
        args.addAll(sources);
        assertEquals(0, compiler.run(null, null, null, args.toArray(String[]::new)));
        try (Stream<Path> walk = Files.walk(out)) {
            for (Path p : walk.toList()) {
                Files.setLastModifiedTime(p, mtime);
            }
        }
        Path jar = work.resolve(name + ".jar");
        ReproducibleBuildVerifier.writeReproducibleJar(out, jar, null);
        return jar;
    }
}
