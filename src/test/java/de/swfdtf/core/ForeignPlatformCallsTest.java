package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** #5526: {@link ForeignPlatformCalls}. */
class ForeignPlatformCallsTest {

    private static final boolean MAC =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    private static final Pattern NATIVE_METHOD = Pattern.compile(
            "(?m)^\\s*(?:(?:public|protected|private|static|final|synchronized)\\s+)*native\\s+\\S+.*\\(");

    @Test
    void macSystemCallsWorkViaFfm() {
        assumeTrue(MAC, "libc/IOKit nur auf macOS");
        long memory = ForeignPlatformCalls.physicalMemoryBytes().orElseThrow();
        com.sun.management.OperatingSystemMXBean os = (com.sun.management.OperatingSystemMXBean)
                java.lang.management.ManagementFactory.getOperatingSystemMXBean();
        assertEquals(os.getTotalMemorySize(), memory);
        double remaining = ForeignPlatformCalls.powerTimeRemainingSeconds().orElseThrow();
        assertTrue(remaining == -1.0 || remaining == -2.0 || remaining >= 0.0, "IOKit: " + remaining);
        assertTrue(ForeignPlatformCalls.dwmCompositionEnabled().isEmpty());
    }

    @Test
    void dbusLibraryAnswersViaFfm() {
        assumeTrue(Files.exists(Path.of("/opt/homebrew/lib/libdbus-1.3.dylib")), "libdbus nicht installiert");
        String version = ForeignPlatformCalls.dbusVersion().orElseThrow();
        assertTrue(version.matches("1\\.\\d+\\.\\d+"), version);
    }

    @Test
    void buildContainsNoOwnJniLibrary() throws IOException {
        List<String> offenders;
        try (Stream<Path> files = Files.walk(Path.of("src"))) {
            offenders = files.filter(Files::isRegularFile).filter(ForeignPlatformCallsTest::isJni)
                    .map(Path::toString).toList();
        }
        assertEquals(List.of(), offenders);
        String build = Files.readString(Path.of("build.gradle"));
        assertTrue(!build.contains("cpp-library") && !build.contains("cpp-application"));
    }

    private static boolean isJni(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".dll") || name.endsWith(".so") || name.endsWith(".dylib") || name.endsWith(".jnilib")
                || name.endsWith(".c") || name.endsWith(".cpp")) {
            return true;
        }
        if (!name.endsWith(".java")) {
            return false;
        }
        try {
            String source = Files.readString(file);
            // TeaVM-"native"-Methoden (Web-Build) sind JavaScript-Bindungen, kein JNI.
            return NATIVE_METHOD.matcher(source).find() && !source.contains("org.teavm.");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
