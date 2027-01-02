package de.swfdtf.assets;

import de.swfdtf.assets.CompositeCacheKey.Factor;
import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CompositeCacheKey} ({@code #5684}). */
class CompositeCacheKeyTest {

    /**
     * Akzeptanz: Änderung nur der Zielplattform erzeugt einen neuen Schlüssel; übrige Faktoren bleiben getrennt
     * prüfbar.
     */
    @Test
    void changingOnlyPlatformCreatesNewHashAndReportsOnlyPlatformFactor() {
        ContentHash src = ContentHash.of(new byte[] {1, 2, 3});
        ContentHash cfg = ContentHash.of(new byte[] {4, 5, 6});
        ContentHash dep = ContentHash.of(new byte[] {7, 8, 9});
        CompositeCacheKey base = new CompositeCacheKey(
                src, cfg, "kagayaki.texture.netpbm", 1, "desktop-gl", Map.of("tileset", dep));

        CompositeCacheKey otherPlatform = base.withPlatform("web-wasm32");
        assertNotEquals(base.hash(), otherPlatform.hash());
        assertEquals(Set.of(Factor.PLATFORM), base.changedFactors(otherPlatform));

        // Groß-/Kleinschreibung der Plattform wird normalisiert.
        assertEquals(base.hash(), base.withPlatform("DESKTOP-GL").hash());
        assertTrue(base.changedFactors(base.withPlatform("DESKTOP-GL")).isEmpty());
    }

    @Test
    void everyFactorChangesHashIndependently() {
        ContentHash s1 = ContentHash.of(new byte[] {1});
        ContentHash s2 = ContentHash.of(new byte[] {2});
        ContentHash c1 = ContentHash.of(new byte[] {3});
        ContentHash c2 = ContentHash.of(new byte[] {4});
        ContentHash d1 = ContentHash.of(new byte[] {5});
        ContentHash d2 = ContentHash.of(new byte[] {6});

        CompositeCacheKey base = new CompositeCacheKey(s1, c1, "imp.a", 1, "linux-x64", Map.of("d", d1));

        CompositeCacheKey bySource = base.withSourceHash(s2);
        assertNotEquals(base.hash(), bySource.hash());
        assertEquals(EnumSet.of(Factor.SOURCE), base.changedFactors(bySource));

        CompositeCacheKey bySettings = base.withSettingsHash(c2);
        assertNotEquals(base.hash(), bySettings.hash());
        assertEquals(EnumSet.of(Factor.SETTINGS), base.changedFactors(bySettings));

        CompositeCacheKey byVersion = base.withImporterVersion(2);
        assertNotEquals(base.hash(), byVersion.hash());
        assertEquals(EnumSet.of(Factor.IMPORTER), base.changedFactors(byVersion));

        CompositeCacheKey byDeps = base.withDependencies(Map.of("d", d2));
        assertNotEquals(base.hash(), byDeps.hash());
        assertEquals(EnumSet.of(Factor.DEPENDENCIES), base.changedFactors(byDeps));

        CompositeCacheKey multi = base.withPlatform("android-arm64").withImporterVersion(3);
        assertEquals(EnumSet.of(Factor.PLATFORM, Factor.IMPORTER), base.changedFactors(multi));
    }
}
