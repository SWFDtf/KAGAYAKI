package de.swfdtf.assets;

import de.swfdtf.assets.ImporterDeterminismChecker.CheckReport;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ImporterDeterminismChecker} ({@code #5685}). */
class ImporterDeterminismCheckerTest {

    /** Akzeptanz: Test-Importer mit Zeitstempel im Output wird als nicht deterministisch markiert. */
    @Test
    void flagsImporterWithTimestampInOutputAsNonDeterministic() {
        AtomicLong fakeClock = new AtomicLong(1_700_000_000_000L);
        AssetImporter timestamped = new AssetImporter() {
            @Override
            public String id() {
                return "test.timestamped";
            }

            @Override
            public int version() {
                return 1;
            }

            @Override
            public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
                String payload = "ts=" + fakeClock.incrementAndGet() + ";len=" + source.length;
                context.writeArtifact("meta.txt", payload.getBytes(StandardCharsets.UTF_8));
            }
        };

        CheckReport report = ImporterDeterminismChecker.verify(
                timestamped, AssetGuid.newGuid(), new byte[] {1, 2, 3}, ImportSettings.EMPTY);
        assertFalse(report.deterministic());
        assertEquals("test.timestamped", report.importerId());
        assertEquals(2, report.runs());
        assertFalse(report.differences().isEmpty());
        assertTrue(report.differences().get(0).contains("meta.txt"));
    }

    @Test
    void deterministicImporterPassesVerification() {
        CheckReport report = ImporterDeterminismChecker.verify(
                new PpmTextureImporter(), AssetGuid.newGuid(),
                CountingImporter.ppm(4, 4, 7), ImportSettings.EMPTY, 3);
        assertTrue(report.deterministic());
        assertEquals(3, report.runs());
        assertTrue(report.differences().isEmpty());
    }
}
