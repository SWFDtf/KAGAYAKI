package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanz {@code #1702}: Bit-Interleave und De-Interleave sind für alle 10-Bit-Koordinaten bijektiv umkehrbar. */
class MortonCode3DTest {

    /** Vollständig: jede Koordinate {@code (0..1023)³} wird kodiert und wieder dekodiert (Injektivität). */
    @Test
    void everyCoordinateRoundTripsThroughEncodeAndDecode() {
        AtomicLong failures = new AtomicLong();
        IntStream.range(0, 1024).parallel().forEach(x -> {
            for (int y = 0; y < 1024; y++) {
                for (int z = 0; z < 1024; z++) {
                    int code = MortonCode3D.encode(x, y, z);
                    if (MortonCode3D.decodeX(code) != x || MortonCode3D.decodeY(code) != y
                            || MortonCode3D.decodeZ(code) != z) {
                        failures.incrementAndGet();
                    }
                }
            }
        });
        assertEquals(0L, failures.get(), "Dekodierung nicht umkehrbar");
    }

    /** Surjektiv: jeder der {@code 2^30} Codes wird von genau den dekodierten Koordinaten wieder erzeugt. */
    @Test
    void everyThirtyBitCodeIsReproducedFromItsDecodedCoordinates() {
        AtomicLong failures = new AtomicLong();
        IntStream.range(0, 1 << 14).parallel().forEach(hi -> {
            int base = hi << 16;
            for (int lo = 0; lo < (1 << 16); lo++) {
                int code = base | lo;
                int back = MortonCode3D.encode(MortonCode3D.decodeX(code), MortonCode3D.decodeY(code),
                        MortonCode3D.decodeZ(code));
                if (back != code) {
                    failures.incrementAndGet();
                }
            }
        });
        assertEquals(0L, failures.get(), "Kodierung nicht umkehrbar");
    }

    @Test
    void knownCodesMatchInterleavingOrder() {
        assertEquals(0, MortonCode3D.encode(0, 0, 0));
        assertEquals(1, MortonCode3D.encode(1, 0, 0));
        assertEquals(2, MortonCode3D.encode(0, 1, 0));
        assertEquals(4, MortonCode3D.encode(0, 0, 1));
        assertEquals((1 << 30) - 1, MortonCode3D.encode(1023, 1023, 1023));
    }

    @Test
    void outOfRangeCoordinatesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> MortonCode3D.encode(1024, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> MortonCode3D.encode(0, -1, 0));
    }
}
