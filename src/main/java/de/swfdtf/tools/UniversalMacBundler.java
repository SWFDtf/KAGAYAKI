package de.swfdtf.tools;

import de.swfdtf.platform.MacGameModeInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Baut ein Universal-macOS-{@code .app} ({@code #2845}): je eine {@code jlink}-Runtime für Apple Silicon und
 * Intel nebeneinander ({@code Contents/runtime/<arch>}), mit {@code lipo} zusammengeführte Natives
 * ({@code Contents/natives}) und ein kleiner Launcher, der für beide Architekturen mit {@code clang} übersetzt und
 * mit {@code lipo -create} zu einem Binary verbunden wird.
 *
 * <p>Die Runtimes werden bewusst nicht dateiweise verschmolzen: {@code lib/modules} unterscheidet sich je
 * Architektur. Benötigt macOS mit {@code lipo} und {@code clang} (Xcode Command Line Tools). Das Ergebnis ist
 * unsigniert; signiert wird mit {@link MacNotarizationPipeline}.</p>
 */
public final class UniversalMacBundler {

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._-]{0,63}");
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9.-]{1,128}");

    private static final String LAUNCHER_SOURCE = """
            #include <limits.h>
            #include <mach-o/dyld.h>
            #include <stdint.h>
            #include <stdio.h>
            #include <stdlib.h>
            #include <string.h>
            #include <unistd.h>

            #if defined(__arm64__)
            #define RUNTIME_ARCH "arm64"
            #else
            #define RUNTIME_ARCH "x86_64"
            #endif

            static void strip_last(char *path) {
                char *slash = strrchr(path, '/');
                if (slash != NULL) {
                    *slash = '\\0';
                }
            }

            int main(int argc, char **argv) {
                char raw[PATH_MAX];
                char contents[PATH_MAX];
                uint32_t size = sizeof(raw);
                if (_NSGetExecutablePath(raw, &size) != 0 || realpath(raw, contents) == NULL) {
                    return 70;
                }
                strip_last(contents);
                strip_last(contents);
                char java[PATH_MAX + 64];
                char library[PATH_MAX + 64];
                char jar[PATH_MAX + 128];
                snprintf(java, sizeof(java), "%s/runtime/" RUNTIME_ARCH "/bin/java", contents);
                snprintf(library, sizeof(library), "-Dorg.lwjgl.librarypath=%s/natives", contents);
                snprintf(jar, sizeof(jar), "%s/app/" APP_JAR, contents);
                char **args = calloc((size_t) argc + 6, sizeof(char *));
                if (args == NULL) {
                    return 71;
                }
                int n = 0;
                args[n++] = java;
                args[n++] = "-XstartOnFirstThread";
                args[n++] = library;
                args[n++] = "-jar";
                args[n++] = jar;
                for (int i = 1; i < argc; i++) {
                    args[n++] = argv[i];
                }
                execv(java, args);
                perror(java);
                return 72;
            }
            """;

    /**
     * Eingaben eines Bundles.
     *
     * @param appName       Anzeige- und Binary-Name
     * @param bundleId      {@code CFBundleIdentifier}
     * @param version       Versionsnummer
     * @param appJar        ausführbares Anwendungs-JAR
     * @param arm64Runtime  {@code jlink}-Runtime für Apple Silicon
     * @param x64Runtime    {@code jlink}-Runtime für Intel
     * @param arm64Natives  Verzeichnis mit arm64-{@code .dylib}s oder {@code null}
     * @param x64Natives    Verzeichnis mit x86_64-{@code .dylib}s gleichen Namens oder {@code null}
     */
    public record Spec(String appName, String bundleId, String version, Path appJar, Path arm64Runtime,
                       Path x64Runtime, Path arm64Natives, Path x64Natives) {

        /** Prüft Namen und Pflichtfelder. */
        public Spec {
            Objects.requireNonNull(appJar, "appJar");
            Objects.requireNonNull(arm64Runtime, "arm64Runtime");
            Objects.requireNonNull(x64Runtime, "x64Runtime");
            if (!SAFE_NAME.matcher(appName).matches() || !SAFE_ID.matcher(bundleId).matches()
                    || !SAFE_ID.matcher(version).matches()
                    || !SAFE_NAME.matcher(String.valueOf(appJar.getFileName())).matches()) {
                throw new IllegalArgumentException("Unzulässiger App-Name, Bundle-ID, Version oder JAR-Name");
            }
            if ((arm64Natives == null) != (x64Natives == null)) {
                throw new IllegalArgumentException("Natives nur für eine Architektur angegeben");
            }
        }
    }

    private UniversalMacBundler() {
    }

    /**
     * Erzeugt {@code <outputDir>/<appName>.app}.
     *
     * @param spec      Eingaben
     * @param outputDir Zielverzeichnis
     * @return Pfad des Bundles
     * @throws IOException wenn eine Eingabe nicht zur Architektur passt oder ein Werkzeug fehlschlägt
     */
    public static Path build(Spec spec, Path outputDir) throws IOException {
        requireArch(spec.arm64Runtime().resolve("bin/java"), "arm64");
        requireArch(spec.x64Runtime().resolve("bin/java"), "x86_64");
        Path app = outputDir.toAbsolutePath().resolve(spec.appName() + ".app");
        if (Files.exists(app)) {
            throw new IOException("Bundle existiert bereits: " + app);
        }
        Path contents = app.resolve("Contents");
        Files.createDirectories(contents.resolve("MacOS"));
        Files.createDirectories(contents.resolve("app"));
        Files.copy(spec.appJar(), contents.resolve("app").resolve(spec.appJar().getFileName()));
        copyTree(spec.arm64Runtime(), contents.resolve("runtime/arm64"));
        copyTree(spec.x64Runtime(), contents.resolve("runtime/x86_64"));
        if (spec.arm64Natives() != null) {
            mergeNatives(spec.arm64Natives(), spec.x64Natives(), contents.resolve("natives"));
        }
        Files.writeString(contents.resolve("Info.plist"), infoPlist(spec), StandardCharsets.UTF_8);
        buildLauncher(spec, contents.resolve("MacOS").resolve(spec.appName()));
        return app;
    }

    /**
     * Liefert die Ausgabe von {@code lipo -info} für ein Mach-O-Binary.
     *
     * @param binary Datei
     * @return Ausgabezeile
     * @throws IOException wenn {@code lipo} fehlschlägt
     */
    public static String lipoInfo(Path binary) throws IOException {
        return run(List.of("lipo", "-info", binary.toString()));
    }

    private static void requireArch(Path binary, String arch) throws IOException {
        if (!List.of(lipoInfo(binary).replaceFirst("(?s)^.*: ", "").split("\\s+")).contains(arch)) {
            throw new IOException(binary + " enthält keine Architektur " + arch);
        }
    }

    private static void mergeNatives(Path arm64, Path x64, Path target) throws IOException {
        Files.createDirectories(target);
        List<String> names;
        try (Stream<Path> a = Files.list(arm64); Stream<Path> b = Files.list(x64)) {
            names = a.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".dylib")).sorted().toList();
            List<String> other = b.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".dylib")).sorted()
                    .toList();
            if (!names.equals(other)) {
                throw new IOException("Natives unterscheiden sich: " + names + " / " + other);
            }
        }
        for (String name : names) {
            requireArch(arm64.resolve(name), "arm64");
            requireArch(x64.resolve(name), "x86_64");
            lipoCreate(arm64.resolve(name), x64.resolve(name), target.resolve(name));
        }
    }

    private static void lipoCreate(Path arm64, Path x64, Path target) throws IOException {
        run(List.of("lipo", "-create", arm64.toString(), x64.toString(), "-output", target.toString()));
    }

    private static void buildLauncher(Spec spec, Path target) throws IOException {
        Path work = Files.createTempDirectory("kagayaki-launcher");
        try {
            Path source = work.resolve("launcher.c");
            Files.writeString(source, LAUNCHER_SOURCE, StandardCharsets.UTF_8);
            List<Path> slices = new ArrayList<>();
            for (String arch : List.of("arm64", "x86_64")) {
                Path slice = work.resolve("launcher-" + arch);
                run(List.of("clang", "-arch", arch, "-O2", "-Wall", "-Werror", "-mmacosx-version-min=11.0",
                        "-DAPP_JAR=\"" + spec.appJar().getFileName() + "\"", source.toString(), "-o",
                        slice.toString()));
                slices.add(slice);
            }
            lipoCreate(slices.get(0), slices.get(1), target);
        } finally {
            try (Stream<Path> walk = Files.walk(work)) {
                for (Path file : walk.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        }
    }

    private static void copyTree(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file).toString()), LinkOption.NOFOLLOW_LINKS,
                        StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static String infoPlist(Spec spec) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" \
                "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                <plist version="1.0">
                <dict>
                    <key>CFBundleExecutable</key><string>%1$s</string>
                    <key>CFBundleIdentifier</key><string>%2$s</string>
                    <key>CFBundleName</key><string>%1$s</string>
                    <key>CFBundlePackageType</key><string>APPL</string>
                    <key>CFBundleShortVersionString</key><string>%3$s</string>
                    <key>CFBundleVersion</key><string>%3$s</string>
                    <key>LSMinimumSystemVersion</key><string>11.0</string>
                    <key>LSArchitecturePriority</key><array><string>arm64</string><string>x86_64</string></array>
                    %4$s
                </dict>
                </plist>
                """.formatted(spec.appName(), spec.bundleId(), spec.version(), MacGameModeInfo.plistEntry());
    }

    static String run(List<String> command) throws IOException {
        Path log = Files.createTempFile("kagayaki-tool", ".log");
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile())
                    .start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Zeitüberschreitung: " + command.get(0));
            }
            String output = Files.readString(log, StandardCharsets.UTF_8).strip();
            if (process.exitValue() != 0) {
                throw new IOException(command.get(0) + " endete mit " + process.exitValue() + ": " + output);
            }
            return output;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Abgebrochen: " + command.get(0), ex);
        } finally {
            Files.deleteIfExists(log);
        }
    }
}
