package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Größe des beschnittenen Laufzeit-Bundles ({@code #5609}); den Start belegt {@code MicroRuntimeBundleGpuTest}. */
class MicroRuntimeBundlerTest {

    @Test
    void prunedStandaloneBundleStaysBelowTenMegabytes(@TempDir Path dir) throws IOException {
        List<Path> classpath = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(p -> p.matches(".*(classes[/\\\\]java[/\\\\]main|resources[/\\\\]main)")
                        || new File(p).getName().matches("(lwjgl|joml|gson|concentus|jhdf).*\\.jar"))
                .map(Path::of)
                .filter(p -> p.toFile().exists())
                .toList();
        Path jar = dir.resolve("mini.jar");
        MicroRuntimeBundler.Report report = MicroRuntimeBundler.build(classpath, "de.swfdtf.StandaloneMain",
                Set.of("de.swfdtf.tools.StudioWindowController"), jar);
        System.out.println("Mikro-Bundle: " + report.bytes() + " Bytes, " + report.classes() + " von "
                + report.availableClasses() + " Klassen");
        assertTrue(report.bytes() < 10_000_000L, "Bytes: " + report.bytes());
        assertTrue(report.classes() < report.availableClasses());
        try (JarFile file = new JarFile(jar.toFile())) {
            assertNotNull(file.getEntry("de/swfdtf/ui/GameRuntimeCoordinator.class"));
            assertNull(file.getEntry("de/swfdtf/tools/StudioWindowController.class"));
        }
    }
}
