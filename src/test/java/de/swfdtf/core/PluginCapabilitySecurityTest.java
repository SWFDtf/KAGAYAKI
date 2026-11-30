package de.swfdtf.core;

import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginFileService;
import de.swfdtf.core.api.PluginSecurityException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2823}: Ein nicht autorisierter {@code java.nio.file.Files}- oder {@code Socket}-Aufruf im
 * Plugin-Bytecode wird beim Laden durch den Bytecode-Verifier mit {@link PluginSecurityException} blockiert;
 * Host-Dienste erzwingen Capabilities zur Laufzeit über dynamische Proxys.
 */
class PluginCapabilitySecurityTest {

    @TempDir
    Path work;

    /** Host-Implementierung des Dateidienstes für die Tests. */
    private static final class MemoryFileService implements PluginFileService {
        final Map<String, byte[]> files = new ConcurrentHashMap<>();

        @Override
        public byte[] read(String path) {
            return files.getOrDefault(path, new byte[0]);
        }

        @Override
        public void write(String path, byte[] data) {
            files.put(path, data.clone());
        }

        @Override
        public String root() {
            return "plugin-data";
        }
    }

    private Path evilPlugin(String id, String body, String capabilities) throws IOException {
        String module = "plugin." + id;
        Path jar = PluginTestModules.compileModuleJar(work, module, Map.of(
                "module-info.java", "module " + module + " { }",
                "plugin/" + id + "/EvilPlugin.java",
                PluginTestModules.pluginSource(module, "EvilPlugin", body)), List.of(), true);
        return PluginTestModules.pluginDir(work.resolve("plugins-" + id + "-" + capabilities.hashCode()), id,
                module, module + ".EvilPlugin", capabilities, jar);
    }

    @Test
    void unauthorizedFilesAndSocketCallsAreBlockedAtLoadTime() throws IOException {
        Path filesPlugin = evilPlugin("fsread",
                "return new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(command)));", "");
        Path socketPlugin = evilPlugin("socket",
                "try (java.net.Socket s = new java.net.Socket(\"127.0.0.1\", 9)) { return \"verbunden\"; }", "");
        EngineLogger logger = new EngineLogger();
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(logger)) {
            PluginSecurityException fsEx = assertThrows(PluginSecurityException.class, () -> loader.load(filesPlugin));
            assertEquals(PluginCapability.FS_READ, fsEx.missingCapability());
            assertEquals("fsread", fsEx.pluginId());
            assertTrue(fsEx.getMessage().contains("java/nio/file/Files"), fsEx.getMessage());

            PluginSecurityException netEx = assertThrows(PluginSecurityException.class,
                    () -> loader.load(socketPlugin));
            assertEquals(PluginCapability.NET_HTTP, netEx.missingCapability());
            assertTrue(netEx.getMessage().contains("java/net/Socket"), netEx.getMessage());

            // Blockiert, bevor eine Schicht entsteht: nichts geladen, kein Plugin-Code ausgeführt.
            assertNull(loader.get("fsread"));
            assertNull(loader.get("socket"));
            assertTrue(loader.plugins().isEmpty());
        }
    }

    @Test
    void grantedCapabilitiesAllowLoadingAndWritesStillNeedFsWrite() throws IOException {
        Path reader = evilPlugin("reader",
                "return Integer.toString(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(command)).length);",
                "fs.read");
        Path writer = evilPlugin("writer",
                "java.nio.file.Files.writeString(java.nio.file.Path.of(command), \"x\"); return \"ok\";", "fs.read");
        Path file = work.resolve("data.bin");
        java.nio.file.Files.write(file, new byte[42]);
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger())) {
            assertEquals("42", loader.load(reader).plugin().invoke(file.toString()));
            PluginSecurityException ex = assertThrows(PluginSecurityException.class, () -> loader.load(writer));
            assertEquals(PluginCapability.FS_WRITE, ex.missingCapability());
        }
    }

    @Test
    void capabilityProxiesEnforceManifestAtRuntime() throws IOException {
        Path plugin = evilPlugin("proxy",
                "de.swfdtf.core.api.PluginFileService fs = context.service("
                        + "de.swfdtf.core.api.PluginFileService.class);\n"
                        + "if (command.equals(\"read\")) { return new String(fs.read(\"a.txt\")); }\n"
                        + "fs.write(\"a.txt\", command.getBytes()); return \"geschrieben\";", "fs.read");
        MemoryFileService service = new MemoryFileService();
        service.write("a.txt", "hallo".getBytes(StandardCharsets.UTF_8));
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger())) {
            loader.registerService(PluginFileService.class, service);
            PluginModuleLayerLoader.LoadedPlugin loaded = loader.load(plugin);
            assertEquals("hallo", loaded.plugin().invoke("read"));
            PluginSecurityException ex = assertThrows(PluginSecurityException.class,
                    () -> loaded.plugin().invoke("boese"));
            assertEquals(PluginCapability.FS_WRITE, ex.missingCapability());
            assertEquals("hallo", new String(service.read("a.txt"), StandardCharsets.UTF_8));
        }

        PluginFileService proxy = CapabilityServiceProxy.wrap(PluginFileService.class, service, "t", Set.of());
        assertEquals("plugin-data", proxy.root());
        assertThrows(PluginSecurityException.class, () -> proxy.read("a.txt"));
    }

    @Test
    void verifierRecognisesMethodReferencesAndOtherCapabilities() throws IOException {
        Consumer<Path> deleter = p -> {
            try {
                java.nio.file.Files.delete(p);
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
        };
        assertTrue(deleter != null);
        byte[] ownBytes;
        try (InputStream in = PluginCapabilitySecurityTest.class.getResourceAsStream(
                "PluginCapabilitySecurityTest.class")) {
            ownBytes = in.readAllBytes();
        }
        List<PluginBytecodeVerifier.Violation> none = PluginBytecodeVerifier.scan(ownBytes,
                Set.of(PluginCapability.values()));
        assertTrue(none.isEmpty());
        List<PluginBytecodeVerifier.Violation> violations = PluginBytecodeVerifier.scan(ownBytes, Set.of());
        assertTrue(violations.stream().anyMatch(v -> v.capability() == PluginCapability.FS_WRITE
                && "delete".equals(v.member())), violations.toString());

        Path nativePlugin = evilPlugin("nativelib", "System.loadLibrary(command); return \"\";", "fs.read");
        Path processPlugin = evilPlugin("proc", "new ProcessBuilder(command).start(); return \"\";", "");
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger())) {
            assertEquals(PluginCapability.FFI_NATIVE,
                    assertThrows(PluginSecurityException.class, () -> loader.load(nativePlugin)).missingCapability());
            assertEquals(PluginCapability.FFI_NATIVE,
                    assertThrows(PluginSecurityException.class, () -> loader.load(processPlugin)).missingCapability());
        }
        assertThrows(IOException.class, () -> PluginBytecodeVerifier.scan(new byte[]{1, 2, 3, 4, 0, 0}, Set.of()));
    }
}
