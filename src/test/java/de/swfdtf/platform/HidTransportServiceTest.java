package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless-Integrationstests für die HID-Transport-SPI ({@code #2424}). */
class HidTransportServiceTest {

    private static final int GENERIC_DESKTOP = 0x01;
    private static final int BUTTON = 0x09;
    private static final int VENDOR = 0xFF00;

    /** Gamepad mit Report-IDs: Input 1 (64 Byte), Output 5 (Rumble), Feature 0x10. */
    static final byte[] GAMEPAD_DESCRIPTOR = bytes(
            0x05, 0x01, 0x09, 0x05, 0xA1, 0x01,
            0x85, 0x01,
            0x09, 0x30, 0x09, 0x31, 0x09, 0x32, 0x09, 0x35, 0x15, 0x00, 0x26, 0xFF, 0x00, 0x75, 0x08, 0x95, 0x04,
            0x81, 0x02,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x0E, 0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95, 0x0E, 0x81, 0x02,
            0x75, 0x01, 0x95, 0x02, 0x81, 0x03,
            0x06, 0x00, 0xFF, 0x09, 0x20, 0x15, 0x80, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x39, 0x81, 0x02,
            0x85, 0x05, 0x09, 0x21, 0x15, 0x00, 0x26, 0xFF, 0x00, 0x75, 0x08, 0x95, 0x02, 0x91, 0x02,
            0x85, 0x10, 0x09, 0x22, 0x95, 0x08, 0xB1, 0x02,
            0xC0);

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    private static byte[] inputReport(int seq) {
        byte[] r = new byte[64];
        r[0] = 1;
        r[1] = (byte) seq;
        r[2] = (byte) (255 - (seq & 0xFF));
        r[3] = (byte) 0x80;
        r[4] = (byte) 0x7F;
        int buttons = seq & 0x3FFF;
        r[5] = (byte) buttons;
        r[6] = (byte) (buttons >>> 8);
        for (int i = 7; i < 64; i++) {
            r[i] = (byte) (i - 40 + seq);
        }
        return r;
    }

    @Test
    void reportDescriptorParserComputesLayoutAndDecodesFields() {
        HidReportDescriptor d = HidReportDescriptor.parse(GAMEPAD_DESCRIPTOR);
        assertTrue(d.usesReportIds());
        assertEquals(GENERIC_DESKTOP, d.topLevelUsagePage());
        assertEquals(0x05, d.topLevelUsage());
        assertEquals(64, d.reportLength(HidReportDescriptor.ReportType.INPUT, 1));
        assertEquals(3, d.reportLength(HidReportDescriptor.ReportType.OUTPUT, 5));
        assertEquals(9, d.reportLength(HidReportDescriptor.ReportType.FEATURE, 0x10));
        assertEquals(64, d.maxReportLength());

        HidReportDescriptor.Field buttons = d.findField(HidReportDescriptor.ReportType.INPUT, BUTTON, 3);
        assertNotNull(buttons);
        assertEquals(32, buttons.bitOffset());
        assertEquals(14, buttons.count());
        HidReportDescriptor.Field vendor = d.findField(HidReportDescriptor.ReportType.INPUT, VENDOR, 0x20);
        assertEquals(48, vendor.bitOffset());
        assertEquals(-128, vendor.logicalMin());
        assertEquals(127, vendor.logicalMax());
        assertTrue(d.fields(HidReportDescriptor.ReportType.INPUT, 1).get(2).isConstant());

        byte[] report = inputReport(0b10_0000_0000_0101);
        assertEquals(5, d.read(report, HidReportDescriptor.ReportType.INPUT, GENERIC_DESKTOP, 0x30));
        assertEquals(250, d.read(report, HidReportDescriptor.ReportType.INPUT, GENERIC_DESKTOP, 0x31));
        assertEquals(0x80, d.read(report, HidReportDescriptor.ReportType.INPUT, GENERIC_DESKTOP, 0x32));
        assertEquals(1, d.read(report, HidReportDescriptor.ReportType.INPUT, BUTTON, 1));
        assertEquals(0, d.read(report, HidReportDescriptor.ReportType.INPUT, BUTTON, 2));
        assertEquals(1, d.read(report, HidReportDescriptor.ReportType.INPUT, BUTTON, 3));
        assertEquals(1, d.read(report, HidReportDescriptor.ReportType.INPUT, BUTTON, 14));
        assertEquals((byte) (7 - 40 + 0b10_0000_0000_0101), vendor.value(report, 0, true));

        assertThrows(IllegalArgumentException.class, () -> HidReportDescriptor.parse(bytes(0xA1, 0x01)));
        assertThrows(IllegalArgumentException.class, () -> HidReportDescriptor.parse(bytes(0x26, 0xFF)));
        assertThrows(IllegalArgumentException.class, () -> HidReportDescriptor.parse(bytes(0xB4)));
    }

    @Test
    void mockedHandleReads64ByteReportsWithLowOverheadAndClosesArenaLeakFree() {
        long globalBefore = HidNativeArena.liveBytesGlobal();
        SimulatedHidTransportService service = new SimulatedHidTransportService();
        HidDeviceInfo info = new HidDeviceInfo("sim://usb/1-2", 0x054C, 0x0CE6, "SN1", "Sim", "Pad",
                GENERIC_DESKTOP, 0x05);
        SimulatedHidTransportService.VirtualDevice pad = service.addDevice(info, GAMEPAD_DESCRIPTOR);
        assertEquals(List.of(info), service.enumerate());
        assertEquals(info, service.find(0x054C, 0x0CE6).orElseThrow());
        assertEquals("simulated", service.backendName());

        HidDevice device = service.open(info.path());
        assertTrue(device.isOpen());
        assertEquals(1, service.openHandleCount());
        assertTrue(service.liveNativeBytes() >= 64, "Handle muss nativen Report-Puffer halten");
        HidReportDescriptor d = HidReportDescriptor.parse(device.reportDescriptor());

        byte[] buffer = new byte[64];
        assertEquals(0, device.read(buffer, 0), "leere Queue → Timeout 0");
        int reportsPerRound = 10_000;
        long bestNanos = Long.MAX_VALUE;
        for (int round = 0; round < 5; round++) {
            for (int i = 0; i < reportsPerRound; i++) {
                pad.pushInputReport(inputReport(i));
            }
            long sum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < reportsPerRound; i++) {
                assertEquals(64, device.read(buffer, 0));
                sum += buffer[1] & 0xFF;
            }
            bestNanos = Math.min(bestNanos, System.nanoTime() - start);
            assertTrue(sum > 0);
            assertEquals(reportsPerRound - 1 & 0xFF,
                    d.read(buffer, HidReportDescriptor.ReportType.INPUT, GENERIC_DESKTOP, 0x30));
        }
        double perReadMs = bestNanos / 1e6 / reportsPerRound;
        assertTrue(perReadMs < 0.1, "Overhead je 64-Byte-Report: " + perReadMs + " ms");

        assertEquals(3, device.write(bytes(0x05, 0x40, 0xC0)));
        assertArrayEquals(bytes(0x05, 0x40, 0xC0), pad.outputReports().get(0));
        assertEquals(9, device.sendFeatureReport(bytes(0x10, 1, 2, 3, 4, 5, 6, 7, 8)));
        byte[] feature = new byte[9];
        feature[0] = 0x10;
        assertEquals(9, device.getFeatureReport(feature));
        assertArrayEquals(bytes(0x10, 1, 2, 3, 4, 5, 6, 7, 8), feature);

        device.close();
        device.close();
        assertFalse(device.isOpen());
        assertEquals(0, service.openHandleCount());
        assertEquals(0, service.liveNativeBytes(), "Arena muss nach close() vollständig freigegeben sein");
        assertEquals(globalBefore, HidNativeArena.liveBytesGlobal());
        assertThrows(IllegalStateException.class, () -> device.read(buffer, 0));
        assertThrows(IllegalStateException.class, () -> device.write(bytes(5, 0, 0)));

        HidDevice a = service.open(info.path());
        HidDevice b = service.open(info.path());
        assertEquals(2, service.openHandleCount());
        service.close();
        assertFalse(a.isOpen());
        assertFalse(b.isOpen());
        assertEquals(0, service.liveNativeBytes());
        assertEquals(globalBefore, HidNativeArena.liveBytesGlobal());
        assertThrows(IllegalArgumentException.class, () -> service.open("sim://missing"));
    }

    @Test
    void arenaInvalidatesSegmentsOnClose() {
        HidNativeArena arena = new HidNativeArena();
        HidNativeArena.Segment s = arena.allocate(64);
        s.copyFrom(new byte[]{1, 2, 3}, 0, 3);
        byte[] out = new byte[3];
        s.copyTo(out, 0, 3);
        assertArrayEquals(new byte[]{1, 2, 3}, out);
        assertEquals(64, arena.allocatedBytes());
        arena.close();
        assertFalse(s.isAlive());
        assertEquals(0, arena.allocatedBytes());
        assertEquals(0, arena.segmentCount());
        assertThrows(IllegalStateException.class, () -> s.copyTo(out, 0, 3));
        assertThrows(IllegalStateException.class, () -> arena.allocate(8));
    }

    @Test
    void blockingReadWaitsForReportFromAnotherThread() throws Exception {
        SimulatedHidTransportService service = new SimulatedHidTransportService();
        HidDeviceInfo info = new HidDeviceInfo("sim://bt/7", 1, 2, null, null, null, 1, 5);
        SimulatedHidTransportService.VirtualDevice pad = service.addDevice(info, GAMEPAD_DESCRIPTOR);
        try (HidDevice device = service.open(info.path())) {
            Thread producer = new Thread(() -> pad.pushInputReport(inputReport(42)));
            producer.start();
            byte[] buffer = new byte[64];
            assertEquals(64, device.read(buffer, 5_000));
            assertEquals(42, buffer[1]);
            producer.join();
            assertEquals(0, device.read(buffer, 5));
        }
        assertEquals(0, service.liveNativeBytes());
    }
}
