package de.swfdtf.web.build;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5509}: Der Web-Build mit {@code Class.forName} im Plugin scheitert mit Fundstelle. */
class ForbiddenApiGateTest {

    private static final String PLUGIN = """
            package demo;
            public class Plugin {
                public Class<?> load(String name) throws Exception {
                    return Class.forName(name);
                }
            }
            """;

    @Test
    void webBuildFailsForPluginJarWithClassForName(@TempDir Path temp) throws IOException {
        Path project = Files.createDirectories(temp.resolve("project"));
        Path source = temp.resolve("src/demo/Plugin.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, PLUGIN, StandardCharsets.UTF_8);
        Path classes = temp.resolve("classes");
        assertEquals(0, ToolProvider.getSystemJavaCompiler()
                .run(null, null, null, "-d", classes.toString(), source.toString()));
        Files.createDirectories(project.resolve("plugins"));
        try (OutputStream file = Files.newOutputStream(project.resolve("plugins/demo.jar"));
             JarOutputStream jar = new JarOutputStream(file)) {
            jar.putNextEntry(new JarEntry("demo/Plugin.class"));
            jar.write(Files.readAllBytes(classes.resolve("demo/Plugin.class")));
        }
        String message = failure(temp, project);
        System.out.println("WEB #5509 JAR: " + message);
        assertTrue(message.contains("plugins/demo.jar!demo/Plugin.class:4 Class.forName"), message);
    }

    @Test
    void webBuildFailsForPluginSourceWithClassForName(@TempDir Path temp) throws IOException {
        Path project = Files.createDirectories(temp.resolve("project"));
        Path source = project.resolve("plugins/src/demo/Plugin.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, PLUGIN, StandardCharsets.UTF_8);
        String message = failure(temp, project);
        System.out.println("WEB #5509 Quelle: " + message);
        assertTrue(message.contains("plugins/src/demo/Plugin.java:4 Class.forName"), message);
    }

    private static String failure(Path temp, Path project) {
        String[] args = {temp.resolve("out").toString(), project.toString()};
        return assertThrows(IllegalStateException.class, () -> WebBuild.main(args)).getMessage();
    }
}
