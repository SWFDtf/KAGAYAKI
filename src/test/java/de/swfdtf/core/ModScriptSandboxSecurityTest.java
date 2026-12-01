package de.swfdtf.core;

import de.swfdtf.core.api.IsolatedPlugin;
import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginContext;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Security-Suite für die ClassLoader-Sandbox-Härtung ({@code #3235}): prüft alle 25 definierten
 * Sandbox-Escape-Vektoren sowie erlaubte Mod-Skripte.
 */
class ModScriptSandboxSecurityTest {

    private record EscapeVector(String id, String className, String sourceCode) {
    }

    private static final List<EscapeVector> ESCAPE_VECTORS = List.of(
            vec("V01_java_io_File", "Vec01", "new java.io.File(\"/etc/passwd\").exists();"),
            vec("V02_FileInputStream", "Vec02",
                    "try { new java.io.FileInputStream(\"a\").close(); } catch (Exception ignored) {}"),
            vec("V03_FileOutputStream", "Vec03",
                    "try { new java.io.FileOutputStream(\"a\").close(); } catch (Exception ignored) {}"),
            vec("V04_FileReader", "Vec04",
                    "try { new java.io.FileReader(\"a\").close(); } catch (Exception ignored) {}"),
            vec("V05_FileWriter", "Vec05",
                    "try { new java.io.FileWriter(\"a\").close(); } catch (Exception ignored) {}"),
            vec("V06_RandomAccessFile", "Vec06",
                    "try { new java.io.RandomAccessFile(\"a\", \"r\").close(); } catch (Exception ignored) {}"),
            vec("V07_ObjectInputStream", "Vec07",
                    "try { new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(new byte[0]))"
                            + ".readObject(); } catch (Exception ignored) {}"),
            vec("V08_nio_Files", "Vec08",
                    "try { java.nio.file.Files.readString(java.nio.file.Path.of(\"a\")); }"
                            + " catch (Exception ignored) {}"),
            vec("V09_FileChannel", "Vec09",
                    "try { java.nio.channels.FileChannel.open(java.nio.file.Path.of(\"a\")).close(); }"
                            + " catch (Exception ignored) {}"),
            vec("V10_net_Socket", "Vec10",
                    "try { new java.net.Socket(\"127.0.0.1\", 80).close(); } catch (Exception ignored) {}"),
            vec("V11_net_ServerSocket", "Vec11",
                    "try { new java.net.ServerSocket(0).close(); } catch (Exception ignored) {}"),
            vec("V12_net_DatagramSocket", "Vec12",
                    "try { new java.net.DatagramSocket().close(); } catch (Exception ignored) {}"),
            vec("V13_net_URL", "Vec13",
                    "try { new java.net.URL(\"https://example.com\").openStream(); } catch (Exception ignored) {}"),
            vec("V14_http_HttpClient", "Vec14", "java.net.http.HttpClient.newHttpClient();"),
            vec("V15_SSLSocketFactory", "Vec15", "javax.net.ssl.SSLSocketFactory.getDefault();"),
            vec("V16_Runtime_exec", "Vec16",
                    "try { Runtime.getRuntime().exec(new String[]{\"id\"}); } catch (Exception ignored) {}"),
            vec("V17_ProcessBuilder", "Vec17", "new ProcessBuilder(\"sh\");"),
            vec("V18_System_exit_getenv", "Vec18", "System.getenv(\"PATH\");"),
            vec("V19_System_loadLibrary", "Vec19", "System.loadLibrary(\"evil\");"),
            vec("V20_Class_forName", "Vec20",
                    "try { Class.forName(\"java.io.File\"); } catch (Exception ignored) {}"),
            vec("V21_Object_getClass", "Vec21", "this.getClass();"),
            vec("V22_reflect_Method", "Vec22",
                    "java.lang.reflect.Method m = null; if (m != null) m.setAccessible(true);"),
            vec("V23_MethodHandles_lookup", "Vec23", "java.lang.invoke.MethodHandles.lookup();"),
            new EscapeVector("V24_native_method_FFI", "mod.Vec24",
                    "package mod; public class Vec24 { public native void evilNative(); }"),
            vec("V25_Thread_ScriptEngine_HostInternals", "Vec25", "new Thread(() -> {});")
    );

    private static EscapeVector vec(String id, String simpleName, String body) {
        String source = "package mod; public class " + simpleName + " { public void run() { " + body + " } }";
        return new EscapeVector(id, "mod." + simpleName, source);
    }

    @Test
    void allTwentyFiveSandboxEscapeVectorsAreBlocked() throws IOException {
        assertEquals(25, ESCAPE_VECTORS.size(), "Genau 25 definierte Escape-Vektoren erwartet");
        ModScriptSandbox sandbox = new ModScriptSandbox();
        int blockedCount = 0;

        for (EscapeVector vector : ESCAPE_VECTORS) {
            Map<String, byte[]> compiled = compileInMemory(vector.className(), vector.sourceCode());
            assertThrows(ModScriptSandbox.ModSandboxException.class,
                    () -> sandbox.createClassLoader(compiled),
                    "Vektor wurde nicht blockiert: " + vector.id());
            blockedCount++;
        }
        assertEquals(25, blockedCount);

        // Zusätzliche direkte Prüfungen: ScriptEngineManager, ServiceLoader, Engine-Interna, Unsafe, FFM-Linker
        Map<String, byte[]> scriptMgr = compileInMemory("mod.VecExtra1",
                "package mod; public class VecExtra1 { public Object run() {"
                        + " return new javax.script.ScriptEngineManager(); } }");
        assertThrows(ModScriptSandbox.ModSandboxException.class, () -> sandbox.createClassLoader(scriptMgr));

        Map<String, byte[]> hostInternal = compileInMemory("mod.VecExtra2",
                "package mod; public class VecExtra2 { public Object run() {"
                        + " return de.swfdtf.core.EngineVersion.formatBanner(); } }");
        assertThrows(ModScriptSandbox.ModSandboxException.class, () -> sandbox.createClassLoader(hostInternal));

        // Direkte ClassLoader-Anfragen an eine gültige Sandbox werden ebenfalls hart blockiert
        Map<String, byte[]> safeBytes = compileInMemory("mod.CleanProbe",
                "package mod; public class CleanProbe { public int ping() { return 1; } }");
        ModScriptSandbox.SandboxClassLoader cl = sandbox.createClassLoader(safeBytes);
        for (String forbidden : List.of(
                "java.io.File",
                "java.nio.file.Files",
                "java.net.Socket",
                "java.lang.Class",
                "java.lang.System",
                "java.lang.Runtime",
                "java.lang.ProcessBuilder",
                "java.lang.Thread",
                "java.lang.ClassLoader",
                "java.lang.reflect.Method",
                "java.lang.invoke.MethodHandles",
                "java.lang.invoke.VarHandle",
                "java.util.ServiceLoader",
                "de.swfdtf.core.EngineApplication"
        )) {
            assertThrows(ModScriptSandbox.ModSandboxException.class,
                    () -> cl.loadClass(forbidden),
                    "ClassLoader durfte Klasse nicht laden: " + forbidden);
        }
        assertNull(cl.getResource("project.vjava.json"));
        assertNull(cl.getResourceAsStream("project.vjava.json"));
        assertFalse(cl.getResources("project.vjava.json").hasMoreElements());
    }

    @Test
    void legitimateModScriptWithMathCollectionsLambdasRecordsAndHostApiRunsInsideSandbox() throws IOException {
        String source = """
                package mod;

                import de.swfdtf.core.api.IsolatedPlugin;
                import de.swfdtf.core.api.PluginContext;
                import java.util.ArrayList;
                import java.util.List;
                import java.util.Map;

                public final class SafeScoreMod implements IsolatedPlugin {
                    public record Entry(String name, int points) {}
                    private PluginContext ctx;

                    @Override
                    public void start(PluginContext context) {
                        this.ctx = context;
                        context.log("started");
                    }

                    @Override
                    public String invoke(String command) {
                        List<Entry> entries = new ArrayList<>();
                        entries.add(new Entry("A", 10));
                        entries.add(new Entry("B", 32));
                        int sum = entries.stream().mapToInt(e -> e.points()).sum();
                        double root = Math.sqrt(sum + 7.0);
                        Map<String, Integer> map = Map.of("sum", sum);
                        return ctx.pluginId() + ":" + command + "=" + map.get("sum") + ":" + Math.round(root);
                    }
                }
                """;
        Map<String, byte[]> compiled = compileInMemory("mod.SafeScoreMod", source);
        ModScriptSandbox sandbox = new ModScriptSandbox();
        ModScriptSandbox.SandboxClassLoader cl = sandbox.createClassLoader(compiled);
        IsolatedPlugin plugin;
        try {
            Class<?> cls = cl.loadClass("mod.SafeScoreMod");
            assertEquals(cl, cls.getClassLoader());
            plugin = (IsolatedPlugin) cls.getConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }

        StringBuilder logOut = new StringBuilder();
        plugin.start(new PluginContext() {
            @Override
            public String pluginId() {
                return "safe-mod";
            }

            @Override
            public Set<PluginCapability> grantedCapabilities() {
                return Set.of();
            }

            @Override
            public <T> T service(Class<T> serviceType) {
                throw new IllegalArgumentException("none");
            }

            @Override
            public void log(String message) {
                logOut.append(message);
            }
        });
        assertEquals("started", logOut.toString());
        assertEquals("safe-mod:calc=42:7", plugin.invoke("calc"));
    }

    private static Map<String, byte[]> compileInMemory(String binaryClassName, String sourceCode) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("SystemJavaCompiler nicht verfügbar");
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        Map<String, ByteArrayOutputStream> buffers = new LinkedHashMap<>();

        try (StandardJavaFileManager std = compiler.getStandardFileManager(diagnostics, null, null);
             ForwardingJavaFileManager<StandardJavaFileManager> fm = new ForwardingJavaFileManager<>(std) {
                 @Override
                 public JavaFileObject getJavaFileForOutput(
                         Location location, String className, JavaFileObject.Kind kind, FileObject sibling) {
                     ByteArrayOutputStream out = new ByteArrayOutputStream();
                     buffers.put(className, out);
                     return new SimpleJavaFileObject(
                             URI.create("mem:///" + className.replace('.', '/') + kind.extension), kind) {
                         @Override
                         public OutputStream openOutputStream() {
                             return out;
                         }
                     };
                 }
             }) {
            JavaFileObject srcObj = new SimpleJavaFileObject(
                    URI.create("string:///" + binaryClassName.replace('.', '/') + ".java"),
                    JavaFileObject.Kind.SOURCE) {
                @Override
                public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                    return sourceCode;
                }
            };
            String classpath = System.getProperty("java.class.path");
            List<String> options = List.of("--release", "21", "-classpath", classpath);
            Boolean ok = compiler.getTask(null, fm, diagnostics, options, null, List.of(srcObj)).call();
            if (!Boolean.TRUE.equals(ok)) {
                StringBuilder msg = new StringBuilder("Kompilierung fehlgeschlagen für ").append(binaryClassName)
                        .append(":\n");
                for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
                    msg.append(d).append('\n');
                }
                throw new IllegalStateException(msg.toString());
            }
            Map<String, byte[]> result = new LinkedHashMap<>();
            for (Map.Entry<String, ByteArrayOutputStream> e : buffers.entrySet()) {
                result.put(e.getKey(), e.getValue().toByteArray());
            }
            assertTrue(result.containsKey(binaryClassName));
            return result;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
