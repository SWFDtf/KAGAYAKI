package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.state.Ed25519;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VJavaPackageClientTest {

    @TempDir
    Path dir;
    private HttpServer server;
    private VJavaPackageClient client;
    private final KeyPair keys = Ed25519.generateKeyPair();

    @BeforeEach
    void startRegistry() throws IOException {
        VJavaPackageClient.Registry store = VJavaPackageClient.Registry.directory(dir.resolve("registry"));
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath().substring(1);
            if ("PUT".equals(exchange.getRequestMethod())) {
                store.write(path, exchange.getRequestBody().readAllBytes());
                exchange.sendResponseHeaders(201, -1);
            } else {
                byte[] data = store.read(path);
                exchange.sendResponseHeaders(data == null ? 404 : 200, data == null ? -1 : data.length);
                if (data != null) {
                    exchange.getResponseBody().write(data);
                }
            }
            exchange.close();
        });
        server.start();
        client = new VJavaPackageClient(VJavaPackageClient.Registry.http(URI.create(
                "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/")));
    }

    @AfterEach
    void stopRegistry() {
        server.stop(0);
    }

    private Path source(String name, String version, String dependencies) throws IOException {
        Path pkg = Files.createDirectories(dir.resolve("src-" + name + "-" + version));
        Files.writeString(pkg.resolve(VJavaPackageClient.MANIFEST_FILE), "{\"name\":\"" + name
                + "\",\"version\":\"" + version + "\",\"description\":\"Dialog-Helfer\",\"license\":\"MIT\","
                + "\"dependencies\":{" + dependencies + "}}");
        Files.writeString(pkg.resolve("lib.vjava"), "module " + name + "\nlet version = \"" + version + "\"\n");
        return pkg;
    }

    private static List<String> tree(Path root) throws IOException {
        List<String> out = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.filter(Files::isRegularFile).sorted().toList()) {
                out.add(root.relativize(p) + "=" + Files.readString(p));
            }
        }
        return out;
    }

    @Test
    void publishSearchInstallUpdatesLockfileReproducibly() throws IOException {
        client.publish(source("basis", "1.0.0", ""), keys);
        client.publish(source("dialog", "1.2.0", "\"basis\":\"^1.0.0\""), keys);
        assertEquals(List.of("basis", "dialog"),
                client.search("helfer").stream().map(VJavaPackageClient.Manifest::name).toList());

        Path first = Files.createDirectories(dir.resolve("p1"));
        Map<String, VJavaPackageClient.Locked> locked = client.install(first, "dialog", "^1.0.0");
        assertEquals("1.2.0", locked.get("dialog").version());
        assertEquals("1.0.0", locked.get("basis").version());
        String lock = Files.readString(first.resolve("vjava.lock"));
        assertTrue(lock.contains("dialog") && lock.contains(locked.get("dialog").sha256()), lock);

        // Unabhängige zweite Installation: bytegleiches Lockfile und identischer Paketbaum.
        Path second = Files.createDirectories(dir.resolve("p2"));
        client.install(second, "dialog", "^1.0.0");
        assertEquals(lock, Files.readString(second.resolve("vjava.lock")));
        assertEquals(tree(first), tree(second));

        // Eine neuere Version ändert den gesperrten Stand nicht.
        client.publish(source("basis", "1.1.0", ""), keys);
        Path clone = Files.createDirectories(dir.resolve("p3"));
        Files.writeString(clone.resolve("vjava.lock"), lock);
        client.installLocked(clone);
        assertEquals(tree(first), tree(clone));
        client.install(first, "dialog", "^1.0.0");
        assertEquals(lock, Files.readString(first.resolve("vjava.lock")));
    }

    @Test
    void publishingIsReproducibleAndVersionsAreImmutable() throws IOException {
        Path pkg = source("basis", "1.0.0", "");
        VJavaPackageClient other = new VJavaPackageClient(
                VJavaPackageClient.Registry.directory(dir.resolve("other")));
        assertEquals(other.publish(pkg, keys), client.publish(pkg, keys));
        assertThrows(IOException.class, () -> client.publish(pkg, keys));
        assertThrows(IOException.class,
                () -> client.publish(source("basis", "2.0.0", ""), Ed25519.generateKeyPair()));
    }

    @Test
    void tamperedArchiveOrSignatureLeavesProjectUntouched() throws IOException {
        client.publish(source("basis", "1.0.0", ""), keys);
        Path project = Files.createDirectories(dir.resolve("p"));
        Path index = dir.resolve("registry/index.json");
        String original = Files.readString(index);
        Files.writeString(index, original.replace("\"MIT\"", "\"GPL-3.0\""));
        assertThrows(IOException.class, () -> client.install(project, "basis", "*"));
        Files.writeString(index, original);
        Files.writeString(dir.resolve("registry/packages/basis/1.0.0.zip"), "manipuliert");
        assertThrows(IOException.class, () -> client.install(project, "basis", "*"));
        assertFalse(Files.exists(project.resolve("vjava.lock")));
        assertFalse(Files.exists(project.resolve("vjava_packages")));
    }
}
