package de.swfdtf.platform;

import de.swfdtf.platform.DualSenseReportCodec.Lightbar;
import de.swfdtf.platform.DualSenseReportCodec.Output;
import de.swfdtf.platform.DualSenseReportCodec.Rumble;
import de.swfdtf.platform.DualSenseReportCodec.Trigger;
import org.junit.jupiter.api.Test;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Byte-Level-Tests des {@link DualSenseReportCodec} ({@code #2428}). Die Referenzvektoren stammen aus einer vom
 * Kodierer unabhängigen Python-Implementierung (zlib.crc32 über {@code 0xA2 + Bytes 0..73}, Feldbelegung nach
 * Linux {@code hid-playstation}); Mitschnitte echter Hardware lagen nicht vor.
 */
class DualSenseReportCodecTest {

    private static final HexFormat HEX = HexFormat.of();

    private static final Output LIGHTBAR = Output.none().withLightbar(new Lightbar(255, 0, 0)).withPlayerLeds(0x15);
    private static final Output RUMBLE = Output.none().withRumble(new Rumble(200, 100));
    private static final Output TRIGGER = Output.none()
            .withRightTrigger(new Trigger(1, new byte[] {(byte) 0x90, (byte) 0xA0, (byte) 0xFF}));

    private static final String USB_LIGHTBAR = "0200140000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000015ff0000";
    private static final String USB_RUMBLE = "02030064c8000000000000000000000000000000000000000000000000000000000000"
            + "00000000040000000000000000";
    private static final String USB_TRIGGER = "02040000000000000000000190a0ff0000000000000000000000000000000000000000"
            + "00000000000000000000000000";
    private static final String BT_LIGHTBAR = "3130100014000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000015ff00000000000000000000000000000000000000000000"
            + "00000000e020ef5d";
    private static final String BT_RUMBLE = "313010030064c800000000000000000000000000000000000000000000000000000000"
            + "0000000000000400000000000000000000000000000000000000000000000000000000"
            + "000000009d96245f";
    private static final String BT_TRIGGER = "313010040000000000000000000190a0ff000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000061459fcd";
    private static final String BT_NONE = "3130100000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000004e1c50a7";

    /** Akzeptanz: USB-Header und -Länge gegen Referenzvektoren. */
    @Test
    void usbReportsMatchReferenceVectors() {
        byte[] lightbar = DualSenseReportCodec.encodeUsb(LIGHTBAR);
        assertEquals(DualSenseReportCodec.USB_REPORT_SIZE, lightbar.length);
        assertEquals(0x02, lightbar[0]);
        assertArrayEquals(HEX.parseHex(USB_LIGHTBAR), lightbar);
        assertArrayEquals(HEX.parseHex(USB_RUMBLE), DualSenseReportCodec.encodeUsb(RUMBLE));
        assertArrayEquals(HEX.parseHex(USB_TRIGGER), DualSenseReportCodec.encodeUsb(TRIGGER));
    }

    /** Akzeptanz: Bluetooth-Header ({@code 0x31}, Sequenz, Tag) und CRC32-Trailer gegen Referenzvektoren. */
    @Test
    void bluetoothReportsMatchReferenceVectorsIncludingCrcTrailer() {
        byte[] lightbar = DualSenseReportCodec.encodeBluetooth(LIGHTBAR, 3);
        assertEquals(DualSenseReportCodec.BT_REPORT_SIZE, lightbar.length);
        assertEquals(0x31, lightbar[0]);
        assertEquals(0x30, lightbar[1], "Sequenz 3 in den oberen 4 Bit");
        assertEquals(0x10, lightbar[2]);
        assertEquals(0x5def20e0, DualSenseReportCodec.bluetoothCrc(lightbar));
        assertArrayEquals(HEX.parseHex(BT_LIGHTBAR), lightbar);
        assertArrayEquals(HEX.parseHex(BT_RUMBLE), DualSenseReportCodec.encodeBluetooth(RUMBLE, 3));
        assertArrayEquals(HEX.parseHex(BT_TRIGGER), DualSenseReportCodec.encodeBluetooth(TRIGGER, 3));
        assertArrayEquals(HEX.parseHex(BT_NONE), DualSenseReportCodec.encodeBluetooth(Output.none(), 3));
    }

    /** Der CRC-Trailer wird bei jeder Verfälschung (Inhalt oder Trailer) erkannt. */
    @Test
    void verifyDetectsEveryCorruptedByte() {
        byte[] report = DualSenseReportCodec.encodeBluetooth(LIGHTBAR.withRumble(new Rumble(1, 2)), 15);
        assertTrue(DualSenseReportCodec.verifyBluetooth(report));
        assertEquals(0xF0, report[1] & 0xFF);
        for (int i = 1; i < report.length; i++) {
            byte[] corrupted = report.clone();
            corrupted[i] ^= 0x01;
            assertFalse(DualSenseReportCodec.verifyBluetooth(corrupted), "Byte " + i);
        }
    }

    /** Werte außerhalb des Bytebereichs werden abgewiesen. */
    @Test
    void rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> new Rumble(256, 0));
        assertThrows(IllegalArgumentException.class, () -> new Lightbar(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> Output.none().withPlayerLeds(32));
        assertThrows(IllegalArgumentException.class, () -> new Trigger(1, new byte[11]));
    }
}
