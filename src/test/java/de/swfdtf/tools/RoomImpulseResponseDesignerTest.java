package de.swfdtf.tools;

import de.swfdtf.tools.RoomImpulseResponseDesigner.Room;
import de.swfdtf.tools.RoomImpulseResponseDesigner.Room.Point;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RoomImpulseResponseDesigner} ({@code #1416}). */
class RoomImpulseResponseDesignerTest {

    private static final Room KITCHEN = rectangle(3.0, 4.0, 2.5, 0.3);
    private static final Room CATHEDRAL = rectangle(20.0, 50.0, 25.0, 0.2);

    @Test
    void switchingFromKitchenToCathedralChangesMeasuredRt60AsSabinePredicts() {
        double kitchenMeasured = measureRt60(RoomImpulseResponseDesigner.impulseResponse(KITCHEN, 7L));
        double cathedralMeasured = measureRt60(RoomImpulseResponseDesigner.impulseResponse(CATHEDRAL, 7L));

        assertWithinFraction(KITCHEN.sabineRt60(), kitchenMeasured, 0.15);
        assertWithinFraction(CATHEDRAL.sabineRt60(), cathedralMeasured, 0.15);
        assertTrue(cathedralMeasured > 5.0 * kitchenMeasured, "Kathedrale muss deutlich länger nachhallen");
    }

    @Test
    void exportedImpulseResponseIsValidMonoWav() {
        short[] samples = RoomImpulseResponseDesigner.impulseResponse(KITCHEN, 1L);
        ByteBuffer wav = ByteBuffer.wrap(RoomImpulseResponseDesigner.toWav(samples)).order(ByteOrder.LITTLE_ENDIAN);

        assertEquals("RIFF", ascii(wav, 0));
        assertEquals("WAVE", ascii(wav, 8));
        assertEquals(1, wav.getShort(22), "Mono");
        assertEquals(RoomImpulseResponseDesigner.SAMPLE_RATE, wav.getInt(24));
        assertEquals(16, wav.getShort(34));
        assertEquals(samples.length * 2, wav.getInt(40));
        assertEquals(44 + samples.length * 2, wav.capacity());
    }

    @Test
    void sameSeedGivesIdenticalImpulseResponse() {
        short[] first = RoomImpulseResponseDesigner.impulseResponse(KITCHEN, 42L);
        short[] second = RoomImpulseResponseDesigner.impulseResponse(KITCHEN, 42L);
        assertTrue(Arrays.equals(first, second));
    }

    @Test
    void invalidRoomsAreRejected() {
        List<Point> triangle = List.of(new Point(0, 0), new Point(1, 0), new Point(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Room(List.of(new Point(0, 0)), 2.0, 0.3));
        assertThrows(IllegalArgumentException.class, () -> new Room(triangle, 0.0, 0.3));
        assertThrows(IllegalArgumentException.class, () -> new Room(triangle, 2.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Room(triangle, 2.0, 1.5));
    }

    private static Room rectangle(double width, double depth, double height, double absorption) {
        return new Room(List.of(new Point(0, 0), new Point(width, 0), new Point(width, depth), new Point(0, depth)),
                height, absorption);
    }

    /**
     * Misst RT60 nach Schroeder: rückwärts integrierte Energie-Abklingkurve, Steigung zwischen -5 und -25 dB,
     * auf 60 dB extrapoliert.
     */
    private static double measureRt60(short[] samples) {
        int n = samples.length;
        double[] edc = new double[n];
        double running = 0.0;
        for (int i = n - 1; i >= 0; i--) {
            double s = samples[i] / (double) Short.MAX_VALUE;
            running += s * s;
            edc[i] = running;
        }
        double sumT = 0.0;
        double sumDb = 0.0;
        double sumTT = 0.0;
        double sumTDb = 0.0;
        int count = 0;
        for (int i = 0; i < n; i++) {
            double db = 10.0 * Math.log10(edc[i] / edc[0]);
            if (db <= -5.0 && db >= -25.0) {
                double t = (double) i / RoomImpulseResponseDesigner.SAMPLE_RATE;
                sumT += t;
                sumDb += db;
                sumTT += t * t;
                sumTDb += t * db;
                count++;
            }
        }
        double slope = (count * sumTDb - sumT * sumDb) / (count * sumTT - sumT * sumT);
        return -60.0 / slope;
    }

    private static void assertWithinFraction(double expected, double actual, double fraction) {
        assertTrue(Math.abs(actual - expected) <= fraction * expected,
                "erwartet ~" + expected + " s, gemessen " + actual + " s");
    }

    private static String ascii(ByteBuffer buffer, int offset) {
        byte[] bytes = new byte[4];
        buffer.get(offset, bytes);
        return new String(bytes, StandardCharsets.US_ASCII);
    }
}
