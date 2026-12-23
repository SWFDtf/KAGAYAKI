package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5589}: Ein Mock-Treiber unterhalb der Mindestversion löst den Warnhinweis mit Link aus.
 */
class DriverVersionWarningTest {

    private static final String UPDATE_URL = "https://example.invalid/mock-driver-update";

    private static DriverVersionWarning mockWarning() {
        return new DriverVersionWarning(List.of(new DriverVersionWarning.MinimumDriver("mockvendor",
                "mock renderer", "21.2.0", UPDATE_URL)));
    }

    @Test
    void mockDriverBelowMinimumTriggersWarningWithLink() {
        GpuDriverBlocklist.DriverInfo driver =
                new GpuDriverBlocklist.DriverInfo("MockVendor", "Mock Renderer 9000", "21.1.0");

        Optional<String> warning = mockWarning().check(driver);

        assertTrue(warning.isPresent(), "Warnhinweis fehlt");
        assertTrue(warning.get().contains("21.1.0"));
        assertTrue(warning.get().contains(UPDATE_URL));
    }

    @Test
    void driverAtOrAboveMinimumIsNotWarned() {
        DriverVersionWarning warning = mockWarning();

        assertFalse(warning.check(new GpuDriverBlocklist.DriverInfo("MockVendor", "Mock Renderer 9000",
                "21.2.0")).isPresent());
        assertFalse(warning.check(new GpuDriverBlocklist.DriverInfo("MockVendor", "Mock Renderer 9000",
                "21.10.0")).isPresent(), "21.10.0 ist neuer als 21.2.0");
    }

    @Test
    void unmatchedVendorIsNotWarned() {
        assertFalse(mockWarning().check(new GpuDriverBlocklist.DriverInfo("Other", "Other GPU", "1.0"))
                .isPresent());
    }

    @Test
    void versionsCompareNumericallyPerSegment() {
        assertEquals(0, DriverVersionWarning.compareVersions("21.9", "21.9.0"));
        assertTrue(DriverVersionWarning.compareVersions("21.10", "21.9") > 0);
        assertTrue(DriverVersionWarning.compareVersions("31.0.101.2115", "31.0.101.2116") < 0);
    }
}
