package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5342}: verlustfreier Binär-Round-Trip, mindestens 5x kleiner als der Text. */
class IrBinaryFormatTest {

    private static void roundTrip(KagayakiIr.Module module) {
        byte[] binary = IrBinaryFormat.encode(module);
        KagayakiIr.Module decoded = IrBinaryFormat.decode(binary);
        assertEquals(module, decoded);
        assertEquals(KagayakiIr.print(module), KagayakiIr.print(decoded));
        assertArrayEquals(binary, IrBinaryFormat.encode(decoded));
    }

    private static double ratio(KagayakiIr.Module module) {
        return (double) KagayakiIr.print(module).getBytes(StandardCharsets.UTF_8).length
                / IrBinaryFormat.encode(module).length;
    }

    @Test
    void roundTripIsLosslessAndFiveTimesSmaller() {
        long text = 0;
        long binary = 0;
        double worst = Double.MAX_VALUE;
        int large = 0;
        for (int i = 0; i < 500; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(0x5342L + i).generate(i);
            KagayakiIr.Module module = IrLowering.lowerSource(p.module() + ".vjava", p.source());
            roundTrip(module);
            int length = KagayakiIr.print(module).getBytes(StandardCharsets.UTF_8).length;
            text += length;
            binary += IrBinaryFormat.encode(module).length;
            if (length >= 2000) {
                large++;
                worst = Math.min(worst, ratio(module));
            }
        }
        System.out.println("IrBinaryFormat: gesamt " + text + " B Text, " + binary + " B binär ("
                + (double) text / binary + "x), schlechtestes von " + large + " Modulen ab 2000 B: " + worst + "x");
        assertTrue(text >= 5 * binary, text + " / " + binary);
        assertTrue(large > 50, "große Module: " + large);
        assertTrue(worst >= 5.0, "schlechtestes Verhältnis " + worst);
    }

    @Test
    void specialValuesAnchorsAndForeignFilesSurvive() {
        KagayakiIr.Module module = KagayakiIr.parse("""
                kir 1
                module sonder "ä ü.vjava"

                fn f(%3: float) -> float {
                b0:
                  %9: float = add %3, float NaN @"andere.vjava":7:2
                  %4: float = mul %9, float -0.0
                  %5: float = sub %4, float Infinity @1:1
                  %6: int = builtin toInt(%5) @900000:400
                  %7: int = add %6, int -9223372036854775808 @1:1
                  %8: bool = cmp.eq bool true, bool false
                  ret %5
                }
                """);
        roundTrip(module);
        roundTrip(new KagayakiIr.Module("leer", null, List.of()));
    }

    @Test
    void wrongHeaderVersionAndDamagedDataAreRejected() {
        byte[] data = IrBinaryFormat.encode(IrLowering.lowerSource("opt.vjava", IrPassManagerTest.SOURCE));
        byte[] version = data.clone();
        version[4] = 2;
        byte[] magic = data.clone();
        magic[0] = 'X';
        for (byte[] bad : List.of(version, magic, Arrays.copyOf(data, data.length / 2), new byte[0])) {
            assertThrows(IrBinaryFormat.IrFormatException.class, () -> IrBinaryFormat.decode(bad));
        }
    }
}
