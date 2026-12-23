package de.swfdtf.tools;

import de.swfdtf.state.Ed25519;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyAuditorTest {

    @TempDir
    Path dir;

    @Test
    void vulnerableInstalledPackageIsShownWithFixVersion() throws IOException {
        Path registry = dir.resolve("registry");
        VJavaPackageClient client = new VJavaPackageClient(VJavaPackageClient.Registry.directory(registry));
        KeyPair keys = Ed25519.generateKeyPair();
        for (String version : new String[] {"1.0.0", "1.0.3"}) {
            Path pkg = Files.createDirectories(dir.resolve("netz-" + version));
            Files.writeString(pkg.resolve("vjava.package.json"),
                    "{\"name\":\"netz\",\"version\":\"" + version + "\",\"license\":\"GPL-3.0\"}");
            client.publish(pkg, keys);
        }
        Path project = Files.createDirectories(dir.resolve("projekt"));
        client.install(project, "netz", "1.0.0");
        Path advisories = dir.resolve("advisories.json");
        Files.writeString(advisories, "{\"advisories\":[{\"id\":\"VJSA-1\",\"package\":\"netz\","
                + "\"affected\":\"<1.0.3\",\"fixed\":\"1.0.3\",\"summary\":\"Pfadausbruch\"}]}");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int exit = DependencyAuditor.run(
                new String[] {project.toString(), advisories.toString(), registry.toString()},
                new PrintStream(bytes, true, StandardCharsets.UTF_8));
        String out = bytes.toString(StandardCharsets.UTF_8);
        assertEquals(1, exit, out);
        assertTrue(out.contains("VULNERABILITY netz 1.0.0: VJSA-1 Pfadausbruch (behoben in 1.0.3"), out);
        assertTrue(out.contains("LICENSE netz 1.0.0: Lizenz nicht erlaubt: GPL-3.0"), out);
        assertTrue(out.contains("OUTDATED netz 1.0.0: neuer ist 1.0.3"), out);

        client.install(project, "netz", "1.0.3");
        assertTrue(DependencyAuditor.audit(VJavaPackageClient.readLock(project),
                DependencyAuditor.parseAdvisories(Files.readString(advisories)),
                DependencyAuditor.DEFAULT_LICENSES, java.util.Map.of()).stream()
                .noneMatch(f -> f.kind() == DependencyAuditor.Kind.VULNERABILITY));
    }
}
