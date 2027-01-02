package de.swfdtf.platform;

import de.swfdtf.platform.HidDescriptorAst.Axis;
import de.swfdtf.platform.HidDescriptorAst.Button;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des HID-Deskriptor-Parsers ({@code #2450}). {@link #WHEEL} und {@link #HOTAS} sind nachgebaute Deskriptoren im
 * Aufbau typischer Geräte. {@link #T16000M} und {@link #TWCS} sind echte Mitschnitte (Thrustmaster-Joystick und
 * -Schubregler) aus der Sammlung {@code github.com/ivyl/input-db}; ein echter Mitschnitt eines Lenkrads fehlt noch.
 * Die erwarteten Bit-Offsets sind unabhängig vom Parser von Hand aus dem Layout hergeleitet.
 */
class HidDescriptorAstTest {

    /** Racing-Wheel ohne Report-IDs: Lenkung 16 Bit, Gas/Bremse/Kupplung je 8 Bit, Hat 4 Bit, 24 Buttons. */
    private static final byte[] WHEEL = hex(
            "05 01 09 04 A1 01 A1 02 "
            + "05 01 09 30 15 00 27 FF FF 00 00 35 00 47 FF FF 00 00 75 10 95 01 81 02 "
            + "05 02 09 C4 09 C5 09 C6 15 00 26 FF 00 35 00 46 FF 00 75 08 95 03 81 02 "
            + "05 01 09 39 15 00 25 07 35 00 46 3B 01 65 14 75 04 95 01 81 42 "
            + "75 04 95 01 81 03 "
            + "05 09 19 01 29 18 15 00 25 01 75 01 95 18 81 02 "
            + "C0 C0");

    /** HOTAS-Joystick mit Report-ID 1: X/Y 10 Bit, Twist 8 Bit signed, Schubregler 8 Bit, Hat, 12 Buttons. */
    private static final byte[] HOTAS = hex(
            "05 01 09 04 A1 01 85 01 09 01 A1 00 "
            + "09 30 09 31 15 00 26 FF 03 35 00 46 FF 03 75 0A 95 02 81 02 "
            + "09 35 15 81 25 7F 35 81 45 7F 75 08 95 01 81 02 "
            + "09 36 15 00 26 FF 00 75 08 95 01 81 02 "
            + "C0 09 39 15 01 25 08 35 00 46 3B 01 65 14 75 04 95 01 81 42 "
            + "05 09 19 01 29 0C 15 00 25 01 75 01 95 0C 81 02 "
            + "75 04 95 01 81 03 "
            + "C0");

    private static final byte[] T16000M = hex(
            "05 01 09 04 A1 01 05 09 19 01 29 10 15 00 25 01 35 00 45 01 75 01 95 10 81 02 05 01 09 39 "
            + "15 00 25 07 35 00 46 3B 01 65 14 75 04 95 01 81 42 81 01 09 30 15 00 26 FF 3F 35 00 46 FF "
            + "3F 65 00 75 0E 95 01 81 02 75 02 95 01 81 01 09 31 75 0E 95 01 81 02 75 02 95 01 81 01 09 "
            + "35 09 36 15 00 26 FF 00 35 00 46 FF 00 65 00 75 08 95 02 81 02 75 08 95 37 81 01 06 00 FF "
            + "27 FF FF 00 00 09 01 75 08 95 04 B1 A2 C0 ");

    private static final byte[] TWCS = hex(
            "05 01 09 04 A1 01 85 01 09 30 09 31 09 35 09 33 09 34 09 36 09 37 15 00 26 FF 03 75 10 95 "
            + "07 81 02 09 32 15 00 27 FF FF 00 00 75 10 95 01 81 02 09 39 15 00 25 07 35 00 46 3B 01 65 "
            + "14 75 04 95 01 81 42 65 00 05 09 19 01 29 0E 15 00 25 01 75 01 95 0E 81 02 75 06 95 01 81 "
            + "01 06 00 FF 09 21 75 08 95 2C 81 02 06 F0 FF 09 40 85 F1 09 47 75 08 95 3F B1 02 C0 ");

    private static byte[] hex(String text) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String token : text.trim().split("\\s+")) {
            out.write(Integer.parseInt(token, 16));
        }
        return out.toByteArray();
    }

    private static void put(byte[] report, int bitOffset, int bits, long value) {
        for (int i = 0; i < bits; i++) {
            if ((value >>> i & 1) != 0) {
                int b = bitOffset + i;
                report[b >>> 3] |= (byte) (1 << (b & 7));
            }
        }
    }

    private static void assertAxis(HidDescriptorAst ast, int page, int id, int offset, int size, int lmin,
                                   int lmax) {
        Axis a = ast.findAxis(page, id);
        assertNotNull(a, "Achse 0x" + Integer.toHexString(page) + ":0x" + Integer.toHexString(id));
        assertEquals(offset, a.bitOffset(), "Offset 0x" + Integer.toHexString(id));
        assertEquals(size, a.bitSize(), "Breite 0x" + Integer.toHexString(id));
        assertEquals(lmin, a.logicalMin());
        assertEquals(lmax, a.logicalMax());
    }

    @Test
    void racingWheelAxesAndButtonsAreExtractedWithExactBitFields() {
        HidDescriptorAst ast = HidDescriptorAst.parse(WHEEL);
        assertFalse(ast.usesReportIds());
        assertEquals(5, ast.axes().size());
        assertAxis(ast, 0x01, 0x30, 0, 16, 0, 65535);
        assertAxis(ast, 0x02, 0xC4, 16, 8, 0, 255);
        assertAxis(ast, 0x02, 0xC5, 24, 8, 0, 255);
        assertAxis(ast, 0x02, 0xC6, 32, 8, 0, 255);
        assertAxis(ast, 0x01, 0x39, 40, 4, 0, 7);
        assertTrue(ast.findAxis(0x01, 0x39).isHat());
        assertEquals(315, ast.findAxis(0x01, 0x39).physicalMax());
        assertEquals(65535, ast.findAxis(0x01, 0x30).physicalMax());

        List<Button> buttons = ast.buttons();
        assertEquals(24, buttons.size());
        for (int i = 0; i < 24; i++) {
            assertEquals(i + 1, buttons.get(i).number());
            assertEquals(48 + i, buttons.get(i).bitOffset());
        }
        // Padding (Bits 44..47) erzeugt weder Achse noch Button.
        assertTrue(ast.fields().stream().anyMatch(f -> f.isConstant() && f.bitOffset() == 44 && f.bitSize() == 4));
    }

    @Test
    void racingWheelReportValuesRoundTripThroughExtractedFields() {
        HidDescriptorAst ast = HidDescriptorAst.parse(WHEEL);
        byte[] report = new byte[9];
        put(report, 0, 16, 0xABCD);
        put(report, 16, 8, 200);
        put(report, 24, 8, 17);
        put(report, 32, 8, 255);
        put(report, 40, 4, 5);
        put(report, 48 + 6, 1, 1);
        put(report, 48 + 23, 1, 1);
        assertEquals(0xABCD, ast.readAxis(report, ast.findAxis(0x01, 0x30)));
        assertEquals(200, ast.readAxis(report, ast.findAxis(0x02, 0xC4)));
        assertEquals(17, ast.readAxis(report, ast.findAxis(0x02, 0xC5)));
        assertEquals(255, ast.readAxis(report, ast.findAxis(0x02, 0xC6)));
        assertEquals(5, ast.readAxis(report, ast.findAxis(0x01, 0x39)));
        for (Button b : ast.buttons()) {
            assertEquals(b.number() == 7 || b.number() == 24, ast.readButton(report, b), "Button " + b.number());
        }
        assertThrows(IllegalArgumentException.class, () -> ast.readAxis(new byte[2], ast.axes().get(1)));
    }

    @Test
    void hotasJoystickWithReportIdAndSignedTwistIsExtractedCorrectly() {
        HidDescriptorAst ast = HidDescriptorAst.parse(HOTAS);
        assertTrue(ast.usesReportIds());
        assertEquals(5, ast.axes().size());
        assertAxis(ast, 0x01, 0x30, 0, 10, 0, 1023);
        assertAxis(ast, 0x01, 0x31, 10, 10, 0, 1023);
        assertAxis(ast, 0x01, 0x35, 20, 8, -127, 127);
        assertAxis(ast, 0x01, 0x36, 28, 8, 0, 255);
        assertAxis(ast, 0x01, 0x39, 36, 4, 1, 8);
        assertTrue(ast.findAxis(0x01, 0x35).signed());
        assertEquals(12, ast.buttons().size());
        assertEquals(40, ast.buttons().get(0).bitOffset());
        assertEquals(51, ast.buttons().get(11).bitOffset());
        assertTrue(ast.axes().stream().allMatch(a -> a.reportId() == 1));

        byte[] report = new byte[1 + 7];
        report[0] = 1;
        int base = 8;
        put(report, base, 10, 512);
        put(report, base + 10, 10, 1023);
        put(report, base + 20, 8, 0x100 - 40);
        put(report, base + 28, 8, 99);
        put(report, base + 36, 4, 3);
        put(report, base + 40 + 11, 1, 1);
        assertEquals(512, ast.readAxis(report, ast.findAxis(0x01, 0x30)));
        assertEquals(1023, ast.readAxis(report, ast.findAxis(0x01, 0x31)));
        assertEquals(-40, ast.readAxis(report, ast.findAxis(0x01, 0x35)));
        assertEquals(99, ast.readAxis(report, ast.findAxis(0x01, 0x36)));
        assertEquals(3, ast.readAxis(report, ast.findAxis(0x01, 0x39)));
        assertTrue(ast.readButton(report, ast.buttons().get(11)));
        assertFalse(ast.readButton(report, ast.buttons().get(0)));
    }

    @Test
    void collectionTreeIsPreserved() {
        HidDescriptorAst ast = HidDescriptorAst.parse(WHEEL);
        assertEquals(1, ast.roots().size());
        HidDescriptorAst.Collection app = assertInstanceOf(HidDescriptorAst.Collection.class, ast.roots().get(0));
        assertEquals(1, app.collectionType());
        assertEquals(new HidDescriptorAst.Usage(1, 4), app.usage());
        HidDescriptorAst.Collection logical =
                assertInstanceOf(HidDescriptorAst.Collection.class, app.children().get(0));
        assertEquals(2, logical.collectionType());
        assertEquals(5, logical.children().size());
    }

    @Test
    void pushPopExtendedUsagesAndDelimitersAreHandled() {
        byte[] data = hex("05 01 09 04 A1 01 A4 05 09 19 01 29 02 15 00 25 01 75 01 95 02 81 02 B4 "
                + "09 30 15 00 26 FF 00 75 08 95 01 81 02 "
                + "0B 31 00 02 00 75 08 95 01 81 02 "
                + "A9 01 09 33 09 34 A9 00 75 08 95 01 81 02 C0");
        HidDescriptorAst ast = HidDescriptorAst.parse(data);
        assertEquals(List.of(new HidDescriptorAst.Usage(9, 1), new HidDescriptorAst.Usage(9, 2)),
                ast.fields().get(0).usages());
        assertEquals(new HidDescriptorAst.Usage(1, 0x30), ast.fields().get(1).usage(0));
        assertEquals(new HidDescriptorAst.Usage(2, 0x31), ast.fields().get(2).usage(0));
        assertEquals(new HidDescriptorAst.Usage(1, 0x33), ast.fields().get(3).usage(0));
        assertEquals(1, ast.fields().get(3).usages().size());
    }

    @Test
    void malformedDescriptorsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> HidDescriptorAst.parse(hex("05 01 09 04 A1 01")));
        assertThrows(IllegalArgumentException.class, () -> HidDescriptorAst.parse(hex("C0")));
        assertThrows(IllegalArgumentException.class, () -> HidDescriptorAst.parse(hex("B4")));
        assertThrows(IllegalArgumentException.class, () -> HidDescriptorAst.parse(hex("05")));
        assertThrows(IllegalArgumentException.class, () -> HidDescriptorAst.parse(hex("FE 04")));
        assertEquals(0, HidDescriptorAst.parse(new byte[0]).axes().size());
    }

    @Test
    void realT16000mJoystickDumpYieldsEveryAxisAndButtonBitField() {
        HidDescriptorAst ast = HidDescriptorAst.parse(T16000M);
        assertFalse(ast.usesReportIds());
        assertEquals(5, ast.axes().size());
        assertAxis(ast, 0x01, 0x39, 16, 4, 0, 7);
        assertAxis(ast, 0x01, 0x30, 24, 14, 0, 16383);
        assertAxis(ast, 0x01, 0x31, 40, 14, 0, 16383);
        assertAxis(ast, 0x01, 0x35, 56, 8, 0, 255);
        assertAxis(ast, 0x01, 0x36, 64, 8, 0, 255);
        assertEquals(16, ast.buttons().size());
        for (int i = 0; i < 16; i++) {
            Button b = ast.buttons().get(i);
            assertEquals(i + 1, b.number());
            assertEquals(i, b.bitOffset());
        }
        byte[] report = new byte[64];
        put(report, 24, 14, 12345);
        put(report, 15, 1, 1);
        assertEquals(12345, ast.readAxis(report, ast.findAxis(0x01, 0x30)));
        assertTrue(ast.readButton(report, ast.buttons().get(15)));
    }

    @Test
    void realTwcsThrottleDumpYieldsEveryAxisAndButtonBitField() {
        HidDescriptorAst ast = HidDescriptorAst.parse(TWCS);
        assertTrue(ast.usesReportIds());
        assertEquals(9, ast.axes().size());
        int[] usages = {0x30, 0x31, 0x35, 0x33, 0x34, 0x36, 0x37};
        for (int i = 0; i < usages.length; i++) {
            assertAxis(ast, 0x01, usages[i], 16 * i, 16, 0, 1023);
        }
        assertAxis(ast, 0x01, 0x32, 112, 16, 0, 65535);
        assertAxis(ast, 0x01, 0x39, 128, 4, 0, 7);
        assertEquals(14, ast.buttons().size());
        for (int i = 0; i < 14; i++) {
            Button b = ast.buttons().get(i);
            assertEquals(i + 1, b.number());
            assertEquals(132 + i, b.bitOffset());
            assertEquals(1, b.reportId());
        }
    }
}
