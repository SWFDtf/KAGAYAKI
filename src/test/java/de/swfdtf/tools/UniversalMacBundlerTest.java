package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Belegt das Universal-Bundle ({@code #2845}). Die arm64-Runtime ist echtes {@code jlink}-Ergebnis; für Intel
 * steht (ohne x86_64-JDK) ein übersetztes x86_64-Stellvertreter-{@code java}.
 */
@EnabledOnOs(OS.MAC)
@Timeout(240)
class UniversalMacBundlerTest {

    private static boolean hasTool(String name) {
        return Files.isExecutable(Path.of("/usr/bin", name));
    }

    private static Path compile(Path dir, String arch, String name, String source, String... extra)
            throws IOException {
        Path c = Files.writeString(dir.resolve(name + "-" + arch + ".c"), source);
        Path out = dir.resolve(name + "-" + arch);
        List<String> command = new java.util.ArrayList<>(List.of("clang", "-arch", arch, c.toString(), "-o",
                out.toString()));
        command.addAll(List.of(extra));
        UniversalMacBundler.run(command);
        return out;
    }

    private static Path appJar(Path dir) throws IOException {
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, "Hello");
        Path source = Files.writeString(dir.resolve("Hello.java"),
                "class Hello { public static void main(String[] a) { "
                        + "System.out.println(\"arm64-runtime \" + a[0]); } }");
        UniversalMacBundler.run(List.of(Path.of(System.getProperty("java.home"), "bin/javac").toString(), "-d",
                dir.toString(), source.toString()));
        Path jar = dir.resolve("game.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.putNextEntry(new ZipEntry("Hello.class"));
            out.write(Files.readAllBytes(dir.resolve("Hello.class")));
        }
        return jar;
    }

    @Test
    void launcherBinaryReportsBothArchitectures(@TempDir Path dir) throws IOException {
        assumeTrue(hasTool("lipo") && hasTool("clang") && "aarch64".equals(System.getProperty("os.arch")));
        Path arm = dir.resolve("rt-arm64");
        UniversalMacBundler.run(List.of(Path.of(System.getProperty("java.home"), "bin/jlink").toString(),
                "--add-modules", "java.base", "--strip-debug", "--no-header-files", "--no-man-pages",
                "--output", arm.toString()));
        Path intel = dir.resolve("rt-x64");
        Files.createDirectories(intel.resolve("bin"));
        Files.copy(compile(dir, "x86_64", "java", "int main(void){return 0;}"), intel.resolve("bin/java"),
                java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
        Path armNatives = Files.createDirectories(dir.resolve("n-arm"));
        Path x64Natives = Files.createDirectories(dir.resolve("n-x64"));
        Files.copy(compile(dir, "arm64", "lib", "int f(void){return 1;}", "-dynamiclib"),
                armNatives.resolve("libdemo.dylib"));
        Files.copy(compile(dir, "x86_64", "lib", "int f(void){return 1;}", "-dynamiclib"),
                x64Natives.resolve("libdemo.dylib"));

        Path app = UniversalMacBundler.build(new UniversalMacBundler.Spec("Demo Game", "de.swfdtf.demo", "1.0.0",
                appJar(dir), arm, intel, armNatives, x64Natives), dir.resolve("dist"));

        Path launcher = app.resolve("Contents/MacOS/Demo Game");
        String info = UniversalMacBundler.lipoInfo(launcher);
        System.out.println("#2845 " + info);
        assertTrue(info.endsWith("are: x86_64 arm64"), info);
        assertTrue(UniversalMacBundler.lipoInfo(app.resolve("Contents/natives/libdemo.dylib"))
                .endsWith("are: x86_64 arm64"));
        // Der arm64-Slice startet die eingebettete Runtime und das JAR wirklich.
        String output = UniversalMacBundler.run(List.of(launcher.toString(), "ok"));
        assertTrue(output.contains("arm64-runtime ok"), output);
        UniversalMacBundler.run(List.of("plutil", "-lint", app.resolve("Contents/Info.plist").toString()));
        // Signierbar: Ad-hoc-Signatur und Prüfung gelingen.
        UniversalMacBundler.run(List.of("codesign", "--force", "--deep", "--sign", "-", app.toString()));
        UniversalMacBundler.run(List.of("codesign", "--verify", "--strict", app.toString()));
    }

    @Test
    void rejectsRuntimeOfWrongArchitectureAndUnsafeNames(@TempDir Path dir) throws IOException {
        assumeTrue(hasTool("lipo") && hasTool("clang"));
        Path runtime = dir.resolve("rt");
        Files.createDirectories(runtime.resolve("bin"));
        Files.copy(compile(dir, "x86_64", "java", "int main(void){return 0;}"), runtime.resolve("bin/java"));
        Path jar = Files.write(dir.resolve("game.jar"), "x".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> UniversalMacBundler.build(new UniversalMacBundler.Spec("Demo",
                "de.swfdtf.demo", "1.0.0", jar, runtime, runtime, null, null), dir.resolve("out")));
        assertThrows(IllegalArgumentException.class, () -> new UniversalMacBundler.Spec("../x", "id", "1", jar,
                runtime, runtime, null, null));
    }
}
