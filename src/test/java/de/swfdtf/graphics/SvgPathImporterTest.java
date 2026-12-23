package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft {@code #1178}: SVG-Pfad-Import nach {@link SplinePath2D}.
 */
class SvgPathImporterTest {

    private static final double PX_TOLERANCE = 0.1;

    @Test
    @DisplayName("#1178 geschlossener SVG-Stern: Stützpunkte innerhalb von 0,1 px zur Referenz")
    void closedStarMatchesReferenceWithinSubPixel() {
        int points = 5;
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < points * 2; i++) {
            double radius = i % 2 == 0 ? 10.0 : 4.0;
            double angle = -Math.PI / 2.0 + Math.PI * i / points;
            d.append(i == 0 ? "M " : " L ")
                    .append(String.format(Locale.ROOT, "%.9f %.9f",
                            radius * Math.cos(angle), radius * Math.sin(angle)));
        }
        d.append(" Z");

        SplinePath2D path = SvgPathImporter.parse(d.toString());
        double[] sampled = path.sample(1);
        assertEquals(points * 2 + 1, sampled.length / 2);
        for (int i = 0; i < points * 2; i++) {
            double radius = i % 2 == 0 ? 10.0 : 4.0;
            double angle = -Math.PI / 2.0 + Math.PI * i / points;
            double expectedX = radius * Math.cos(angle);
            double expectedY = radius * Math.sin(angle);
            assertEquals(expectedX, sampled[2 * i], PX_TOLERANCE);
            assertEquals(expectedY, sampled[2 * i + 1], PX_TOLERANCE);
        }
        assertEquals(sampled[0], sampled[2 * points * 2], 1.0e-9);
        assertEquals(sampled[1], sampled[2 * points * 2 + 1], 1.0e-9);
    }

    @Test
    @DisplayName("#1178 quadratische Kurve wird exakt nach kubisch konvertiert")
    void quadraticCurveConvertsExactly() {
        SplinePath2D path = SvgPathImporter.parse("M0 0 Q 5 10 10 0");
        double[] sampled = path.sample(2);
        assertEquals(5.0, sampled[2], 1.0e-12);
        assertEquals(5.0, sampled[3], 1.0e-12);
        assertEquals(10.0, sampled[4], 1.0e-12);
    }

    @Test
    @DisplayName("#1178 Viertelkreis-Bogen liegt auf dem Kreis und trifft den Endpunkt exakt")
    void quarterArcStaysOnCircle() {
        SplinePath2D path = SvgPathImporter.parse("M 10 0 A 10 10 0 0 1 0 10");
        double[] sampled = path.sample(20);
        for (int i = 0; i < sampled.length; i += 2) {
            assertEquals(10.0, Math.hypot(sampled[i], sampled[i + 1]), 1.0e-2,
                    "kubische Viertelkreis-Näherung weicht höchstens um ca. 0,03 % vom Radius ab");
        }
        assertEquals(0.0, sampled[sampled.length - 2], 1.0e-9);
        assertEquals(10.0, sampled[sampled.length - 1], 1.0e-9);
    }

    @Test
    @DisplayName("#1178 relative Befehle mit kompakten Zahlen werden korrekt aufgelöst")
    void relativeCompactCommandsResolve() {
        SplinePath2D path = SvgPathImporter.parse("m0,0l10,0l0,10z");
        double[] sampled = path.sample(1);
        assertEquals(10.0, sampled[2], 1.0e-12);
        assertEquals(10.0, sampled[5], 1.0e-12);
        assertEquals(0.0, sampled[6], 1.0e-12);
    }

    @Test
    @DisplayName("#1178 nicht unterstützte Befehle werden abgelehnt")
    void unsupportedCommandRejected() {
        assertThrows(IllegalArgumentException.class, () -> SvgPathImporter.parse("M0 0 H10"));
    }
}
