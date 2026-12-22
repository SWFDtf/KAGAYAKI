package de.swfdtf.tools;

import de.swfdtf.tools.RenderParityReport.Result;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link RenderParityReport} für {@code #5510}. Die Backends sind hier synthetische Puffer; echte
 * GLES- oder Web-Screenshots verlangen die Zielumgebung.
 */
class RenderParityReportTest {

    private static final int PIXELS = 16;

    @Test
    void identicalBuffersAreNotDeviating() {
        int[] reference = filled(0xFF336699);

        Result result = RenderParityReport.compare("gl33", reference, reference.clone(), 0);

        assertEquals(0, result.differingPixels());
        assertEquals(0, result.maxChannelDelta());
        assertFalse(result.deviating());
    }

    /** Die absichtlich eingebaute Farbabweichung im GLES-Puffer muss im Bericht rot erscheinen. */
    @Test
    void deliberateColourDeviationOnGlesIsMarkedRedInReport() {
        int[] reference = filled(0xFF336699);
        int[] gles = Arrays.stream(reference).map(RenderParityReportTest::shiftRed).toArray();

        List<Result> results = List.of(
                RenderParityReport.compare("gl33", reference, reference.clone(), 0),
                RenderParityReport.compare("gles3", reference, gles, 0));

        assertTrue(results.get(1).deviating());
        assertEquals(PIXELS, results.get(1).differingPixels());
        assertEquals(40, results.get(1).maxChannelDelta());

        String html = RenderParityReport.toHtml(results);
        assertTrue(html.contains("<tr class=\"fail\"><td>gles3</td>"), html);
        assertTrue(html.contains("<tr class=\"pass\"><td>gl33</td>"), html);
    }

    @Test
    void toleranceSuppressesSmallDeviations() {
        int[] reference = filled(0xFF000000);
        int[] slightlyOff = Arrays.stream(reference).map(p -> p + 3).toArray();

        Result result = RenderParityReport.compare("gles3", reference, slightlyOff, 5);

        assertFalse(result.deviating());
        assertEquals(3, result.maxChannelDelta());
    }

    @Test
    void mismatchedPixelCountsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> RenderParityReport.compare("gl33", new int[2], new int[3], 0));
    }

    private static int[] filled(int argb) {
        int[] pixels = new int[PIXELS];
        Arrays.fill(pixels, argb);
        return pixels;
    }

    /** Verschiebt den roten Kanal um 40. */
    private static int shiftRed(int argb) {
        return argb + (40 << 16);
    }
}
