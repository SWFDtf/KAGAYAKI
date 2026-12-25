package de.swfdtf.web.build;

import de.swfdtf.tools.PortabilityLinter;
import org.teavm.asm.ClassReader;
import org.teavm.asm.ClassVisitor;
import org.teavm.asm.Label;
import org.teavm.asm.MethodVisitor;
import org.teavm.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Verbotene-API-Gate des Web-Builds ({@code #5509}): prüft Projekt-Quelltexte mit dem {@link PortabilityLinter} und
 * die Plugin-JARs unter {@code plugins/} im Bytecode, da der {@code PluginLoader} Plugins als JAR lädt.
 */
public final class ForbiddenApiGate {

    private ForbiddenApiGate() {
    }

    /**
     * Bricht ab, wenn das Projekt im Browser nicht verfügbare APIs nutzt.
     *
     * @param project Projektordner
     * @throws IOException           bei Lesefehlern
     * @throws IllegalStateException mit je einer Zeile {@code datei:zeile api — Grund} pro Fundstelle
     */
    public static void require(Path project) throws IOException {
        List<String> findings = new ArrayList<>();
        for (PortabilityLinter.Finding f : PortabilityLinter.scanTree(project, PortabilityLinter.Target.WEB)) {
            // Tests (setupIde, test/) laufen nie im Browser und werden nicht mituebersetzt.
            if (f.file().endsWith(".java") && (f.file().startsWith("test/") || f.file().startsWith("tests/"))) {
                continue;
            }
            findings.add(f.file() + ":" + f.line() + " " + f.api() + " — " + f.reason());
        }
        Path plugins = project.resolve("plugins");
        if (Files.isDirectory(plugins)) {
            try (Stream<Path> files = Files.list(plugins)) {
                for (Path jar : files.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                    scanJar(jar, "plugins/" + jar.getFileName(), findings);
                }
            }
        }
        if (!findings.isEmpty()) {
            throw new IllegalStateException("Web-Build abgebrochen, verbotene APIs gefunden:\n"
                    + String.join("\n", findings));
        }
    }

    private static void scanJar(Path jar, String name, List<String> findings) throws IOException {
        try (JarFile file = new JarFile(jar.toFile())) {
            for (JarEntry entry : file.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                try (InputStream in = file.getInputStream(entry)) {
                    new ClassReader(in.readAllBytes()).accept(visitor(name + "!" + entry.getName(), findings), 0);
                }
            }
        }
    }

    private static ClassVisitor visitor(String location, List<String> findings) {
        return new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    private int line;

                    @Override
                    public void visitLineNumber(int number, Label start) {
                        line = number;
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String type,
                                                boolean isInterface) {
                        String api = null;
                        if (owner.equals("java/lang/Class") && called.equals("forName")) {
                            api = "Class.forName";
                        } else if (owner.endsWith("ClassLoader") && called.equals("loadClass")) {
                            api = "loadClass";
                        } else if (owner.equals("java/net/URLClassLoader")) {
                            api = "URLClassLoader";
                        } else if (owner.equals("java/io/File")) {
                            api = "java.io.File";
                        }
                        if (api != null) {
                            findings.add(location + ":" + line + " " + api + " (in " + method
                                    + ") — im Browser nicht verfügbar");
                        }
                    }
                };
            }
        };
    }
}
