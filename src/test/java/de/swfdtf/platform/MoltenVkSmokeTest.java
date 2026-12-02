package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Smoke-Render gegen die echte {@code libMoltenVK.dylib} ({@code #4630}); ohne die Bibliothek (Linux-CI) übersprungen.
 */
class MoltenVkSmokeTest {

    private static Optional<Path> library() {
        boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
        List<Path> dirs = RenderBackendSelector.defaultSearchDirectories();
        return mac ? MoltenVkLoader.findVulkanLoader(dirs).or(() -> MoltenVkLoader.findLibrary(dirs))
                : Optional.empty();
    }

    @Test
    void portabilityEnumerationFindsDeviceAndReportsSubsetToRenderer() {
        Optional<Path> lib = library();
        assumeTrue(lib.isPresent(), "libMoltenVK.dylib nicht vorhanden");
        List<MoltenVkLoader.PortabilityReport> received = new ArrayList<>();
        try (MoltenVkLoader loader = MoltenVkLoader.loadDefault(received::add).orElseThrow()) {
            MoltenVkLoader.PortabilityReport report = loader.report();
            assertEquals(1, received.size(), "Renderer erhält genau einen Bericht");
            assertEquals(report.viaVulkanLoader(), report.portabilityEnumeration(),
                    "Portability-Enumeration wird vom Vulkan-Loader angeboten (MoltenVK direkt kennt sie nicht)");
            assertTrue(report.portabilitySubset(), "Metal-Gerät bietet VK_KHR_portability_subset");
            assertEquals(List.of(MoltenVkLoader.PORTABILITY_SUBSET), report.enabledDeviceExtensions());
            assertFalse(report.deviceName().isBlank());
            assertTrue(report.apiVersion() >= ((1 << 22) | (1 << 12)));
            assertTrue(report.unsupportedFeatures().stream().allMatch(f -> !f.isBlank()));
            System.out.println("MoltenVK-Gerät: " + report.deviceName() + ", nicht unterstützt: "
                    + report.unsupportedFeatures());
        }
    }

    @Test
    void smokeRenderClearsOffscreenImageAndReadsBackPixels() {
        Optional<Path> lib = library();
        assumeTrue(lib.isPresent(), "libMoltenVK.dylib nicht vorhanden");
        try (MoltenVkLoader loader = MoltenVkLoader.loadDefault(r -> { }).orElseThrow()) {
            MoltenVkLoader.SmokeResult result = loader.smokeRender(64, 48);
            assertEquals(0xFFFF00FF, result.firstPixel(), "Clear auf Magenta");
            assertTrue(result.uniformPixels(), "alle Pixel identisch");
        }
    }

    @Test
    void directMoltenVkLoadWithoutLoaderStillRendersAndReportsNoEnumeration() {
        Optional<Path> direct = MoltenVkLoader.findLibrary(RenderBackendSelector.defaultSearchDirectories());
        assumeTrue(direct.isPresent() && library().isPresent(), "libMoltenVK.dylib nicht vorhanden");
        try (MoltenVkLoader loader = MoltenVkLoader.load(direct.get(), r -> { })) {
            assertFalse(loader.report().viaVulkanLoader());
            assertFalse(loader.report().portabilityEnumeration(), "ICD direkt bietet die Loader-Extension nicht an");
            assertEquals(0xFFFF00FF, loader.smokeRender(16, 16).firstPixel());
        }
    }

    @Test
    void probeIntegratesWithRenderBackendSelectorWithoutLibrary() {
        RenderBackendSelector.VulkanAvailability missing = MoltenVkLoader.probe(List.of(Path.of("/nonexistent")))
                .probe();
        assertFalse(missing.available());
        assertTrue(missing.reason().contains(MoltenVkLoader.LIBRARY_NAME));
    }
}
