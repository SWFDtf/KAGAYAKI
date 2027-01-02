package de.swfdtf.platform;

import java.util.Arrays;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Kodierer für DualSense-HID-Output-Reports ({@code #2428}): USB (Report-ID {@code 0x02}, 48 Byte) und Bluetooth
 * (Report-ID {@code 0x31}, 78 Byte mit CRC32-Trailer) für Rumble (Haptik), adaptive Trigger, Lightbar und
 * Player-LEDs.
 *
 * <p>Beide Reports tragen dieselbe 47 Byte lange „common“-Struktur; sie beginnt im USB-Report bei Byte 1, im
 * Bluetooth-Report bei Byte 3 (Byte 1 = Sequenz in den oberen 4 Bit, Byte 2 = Tag {@code 0x10}). Der
 * Bluetooth-Trailer (Byte 74–77, Little Endian) ist das Standard-CRC32 (IEEE 802.3) über das Präfix-Byte
 * {@code 0xA2} gefolgt von den Report-Bytes 0–73. Die Feldbelegung folgt der öffentlich dokumentierten
 * Struktur (Linux {@code hid-playstation}). Zustandslos und thread-sicher.</p>
 */
public final class DualSenseReportCodec {

    /** Report-ID des USB-Output-Reports. */
    public static final int USB_REPORT_ID = 0x02;
    /** Länge des USB-Output-Reports in Byte. */
    public static final int USB_REPORT_SIZE = 48;
    /** Report-ID des Bluetooth-Output-Reports. */
    public static final int BT_REPORT_ID = 0x31;
    /** Länge des Bluetooth-Output-Reports in Byte (inkl. 4 Byte CRC). */
    public static final int BT_REPORT_SIZE = 78;
    /** Tag-Byte (Byte 2) des Bluetooth-Reports. */
    public static final int BT_TAG = 0x10;
    /** Präfix-Byte des CRC32 für Output-Reports. */
    public static final int BT_CRC_SEED = 0xA2;
    /** Länge der gemeinsamen Datenstruktur. */
    public static final int COMMON_SIZE = 47;
    /** Anzahl Parameterbytes eines Trigger-Effekts. */
    public static final int TRIGGER_PARAMETERS = 10;

    private static final int USB_COMMON_OFFSET = 1;
    private static final int BT_COMMON_OFFSET = 3;
    private static final int BT_CRC_OFFSET = BT_REPORT_SIZE - 4;

    private static final int FLAG0_COMPATIBLE_VIBRATION = 0x01;
    private static final int FLAG0_HAPTICS_SELECT = 0x02;
    private static final int FLAG0_RIGHT_TRIGGER = 0x04;
    private static final int FLAG0_LEFT_TRIGGER = 0x08;
    private static final int FLAG1_MIC_LED = 0x01;
    private static final int FLAG1_LIGHTBAR = 0x04;
    private static final int FLAG1_PLAYER_LEDS = 0x10;
    private static final int FLAG2_IMPROVED_RUMBLE = 0x04;

    private static final int C_FLAG0 = 0;
    private static final int C_FLAG1 = 1;
    private static final int C_MOTOR_RIGHT = 2;
    private static final int C_MOTOR_LEFT = 3;
    private static final int C_RIGHT_TRIGGER = 10;
    private static final int C_LEFT_TRIGGER = 21;
    private static final int C_FLAG2 = 38;
    private static final int C_MIC_LED = 8;
    private static final int C_PLAYER_LEDS = 43;
    private static final int C_LIGHTBAR = 44;

    /**
     * Motorstärken der Haptik (Rumble).
     *
     * @param left linker (großer) Motor, 0–255
     * @param right rechter (kleiner) Motor, 0–255
     */
    public record Rumble(int left, int right) {

        /**
         * Prüft den Wertebereich.
         *
         * @param left linker Motor
         * @param right rechter Motor
         */
        public Rumble {
            checkByte("left", left);
            checkByte("right", right);
        }
    }

    /**
     * Effekt eines adaptiven Triggers: Modus plus zehn Parameterbytes.
     *
     * @param mode Effektmodus (z. B. {@code 0x00} aus, {@code 0x01} Widerstand, {@code 0x02} Puls)
     * @param parameters bis zu zehn Parameterbytes (fehlende werden mit 0 aufgefüllt)
     */
    public record Trigger(int mode, byte[] parameters) {

        /**
         * Prüft und kopiert die Parameter.
         *
         * @param mode Effektmodus
         * @param parameters Parameterbytes
         */
        public Trigger {
            checkByte("mode", mode);
            if (parameters.length > TRIGGER_PARAMETERS) {
                throw new IllegalArgumentException("Höchstens " + TRIGGER_PARAMETERS + " Parameter");
            }
            parameters = Arrays.copyOf(parameters, TRIGGER_PARAMETERS);
        }

        /**
         * Liefert den ausgeschalteten Trigger.
         *
         * @return Effekt „aus“
         */
        public static Trigger off() {
            return new Trigger(0, new byte[0]);
        }

        /**
         * Liefert eine Kopie der Parameterbytes.
         *
         * @return zehn Parameterbytes
         */
        @Override
        public byte[] parameters() {
            return parameters.clone();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Trigger trigger && mode == trigger.mode
                    && Arrays.equals(parameters, trigger.parameters);
        }

        @Override
        public int hashCode() {
            return 31 * mode + Arrays.hashCode(parameters);
        }
    }

    /**
     * Lightbar-Farbe.
     *
     * @param red Rot, 0–255
     * @param green Grün, 0–255
     * @param blue Blau, 0–255
     */
    public record Lightbar(int red, int green, int blue) {

        /**
         * Prüft den Wertebereich.
         *
         * @param red Rot
         * @param green Grün
         * @param blue Blau
         */
        public Lightbar {
            checkByte("red", red);
            checkByte("green", green);
            checkByte("blue", blue);
        }
    }

    /**
     * Gewünschter Ausgabezustand; nicht gesetzte ({@code null}) Teile werden vom Gerät nicht verändert.
     *
     * @param rumble Rumble oder {@code null}
     * @param rightTrigger Effekt des rechten Triggers (R2) oder {@code null}
     * @param leftTrigger Effekt des linken Triggers (L2) oder {@code null}
     * @param lightbar Lightbar-Farbe oder {@code null}
     * @param playerLeds Player-LED-Maske (Bit 0–4) oder {@code null}
     * @param micMuted Stumm-LED des Mikrofons an oder aus, {@code null} = unverändert ({@code #2585})
     */
    public record Output(Rumble rumble, Trigger rightTrigger, Trigger leftTrigger, Lightbar lightbar,
            Integer playerLeds, Boolean micMuted) {

        /**
         * Prüft die LED-Maske.
         *
         * @param rumble Rumble
         * @param rightTrigger rechter Trigger
         * @param leftTrigger linker Trigger
         * @param lightbar Lightbar
         * @param playerLeds LED-Maske
         * @param micMuted Stumm-LED
         */
        public Output {
            if (playerLeds != null && (playerLeds < 0 || playerLeds > 0x1F)) {
                throw new IllegalArgumentException("playerLeds muss 0..31 sein: " + playerLeds);
            }
        }

        /**
         * Zustand ohne Stumm-LED.
         *
         * @param rumble Rumble
         * @param rightTrigger rechter Trigger
         * @param leftTrigger linker Trigger
         * @param lightbar Lightbar
         * @param playerLeds LED-Maske
         */
        public Output(Rumble rumble, Trigger rightTrigger, Trigger leftTrigger, Lightbar lightbar,
                Integer playerLeds) {
            this(rumble, rightTrigger, leftTrigger, lightbar, playerLeds, null);
        }

        /**
         * Kopie mit Stumm-LED.
         *
         * @param value LED an oder aus
         * @return neuer Zustand
         */
        public Output withMicMuted(boolean value) {
            return new Output(rumble, rightTrigger, leftTrigger, lightbar, playerLeds, value);
        }

        /**
         * Liefert einen Zustand ohne Änderungen.
         *
         * @return leerer Zustand
         */
        public static Output none() {
            return new Output(null, null, null, null, null);
        }

        /**
         * Kopie mit Rumble.
         *
         * @param value Motorstärken
         * @return neuer Zustand
         */
        public Output withRumble(Rumble value) {
            return new Output(value, rightTrigger, leftTrigger, lightbar, playerLeds, micMuted);
        }

        /**
         * Kopie mit Effekt für den rechten Trigger.
         *
         * @param value Effekt
         * @return neuer Zustand
         */
        public Output withRightTrigger(Trigger value) {
            return new Output(rumble, value, leftTrigger, lightbar, playerLeds, micMuted);
        }

        /**
         * Kopie mit Effekt für den linken Trigger.
         *
         * @param value Effekt
         * @return neuer Zustand
         */
        public Output withLeftTrigger(Trigger value) {
            return new Output(rumble, rightTrigger, value, lightbar, playerLeds, micMuted);
        }

        /**
         * Kopie mit Lightbar-Farbe.
         *
         * @param value Farbe
         * @return neuer Zustand
         */
        public Output withLightbar(Lightbar value) {
            return new Output(rumble, rightTrigger, leftTrigger, value, playerLeds, micMuted);
        }

        /**
         * Kopie mit Player-LED-Maske.
         *
         * @param mask Maske (Bit 0–4)
         * @return neuer Zustand
         */
        public Output withPlayerLeds(int mask) {
            return new Output(rumble, rightTrigger, leftTrigger, lightbar, mask, micMuted);
        }
    }

    private DualSenseReportCodec() {
    }

    /**
     * Kodiert den 48-Byte-USB-Output-Report ({@code 0x02}).
     *
     * @param output gewünschter Zustand
     * @return Report inkl. Report-ID an Index 0
     */
    public static byte[] encodeUsb(Output output) {
        byte[] report = new byte[USB_REPORT_SIZE];
        report[0] = (byte) USB_REPORT_ID;
        writeCommon(report, USB_COMMON_OFFSET, Objects.requireNonNull(output, "output"));
        return report;
    }

    /**
     * Kodiert den 78-Byte-Bluetooth-Output-Report ({@code 0x31}) inklusive CRC32-Trailer.
     *
     * @param output gewünschter Zustand
     * @param sequence Sequenznummer (nur die unteren 4 Bit zählen)
     * @return Report inkl. Report-ID an Index 0 und CRC an Byte 74–77
     */
    public static byte[] encodeBluetooth(Output output, int sequence) {
        byte[] report = new byte[BT_REPORT_SIZE];
        report[0] = (byte) BT_REPORT_ID;
        report[1] = (byte) ((sequence & 0x0F) << 4);
        report[2] = (byte) BT_TAG;
        writeCommon(report, BT_COMMON_OFFSET, Objects.requireNonNull(output, "output"));
        int crc = bluetoothCrc(report);
        report[BT_CRC_OFFSET] = (byte) crc;
        report[BT_CRC_OFFSET + 1] = (byte) (crc >>> 8);
        report[BT_CRC_OFFSET + 2] = (byte) (crc >>> 16);
        report[BT_CRC_OFFSET + 3] = (byte) (crc >>> 24);
        return report;
    }

    /**
     * Berechnet den CRC32 eines Bluetooth-Reports: Standard-CRC32 über {@code 0xA2} gefolgt von den Bytes 0–73.
     *
     * @param report Bluetooth-Report (mindestens {@value #BT_REPORT_SIZE} Byte)
     * @return CRC32 als 32-Bit-Wert
     */
    public static int bluetoothCrc(byte[] report) {
        if (report.length < BT_REPORT_SIZE) {
            throw new IllegalArgumentException("Bluetooth-Report muss " + BT_REPORT_SIZE + " Byte lang sein");
        }
        CRC32 crc = new CRC32();
        crc.update(BT_CRC_SEED);
        crc.update(report, 0, BT_CRC_OFFSET);
        return (int) crc.getValue();
    }

    /**
     * Prüft Report-ID, Länge und CRC32-Trailer eines Bluetooth-Reports.
     *
     * @param report Report
     * @return {@code true}, wenn der Trailer zum Inhalt passt
     */
    public static boolean verifyBluetooth(byte[] report) {
        if (report.length != BT_REPORT_SIZE || report[0] != (byte) BT_REPORT_ID) {
            return false;
        }
        int stored = (report[BT_CRC_OFFSET] & 0xFF) | (report[BT_CRC_OFFSET + 1] & 0xFF) << 8
                | (report[BT_CRC_OFFSET + 2] & 0xFF) << 16 | (report[BT_CRC_OFFSET + 3] & 0xFF) << 24;
        return stored == bluetoothCrc(report);
    }

    private static void writeCommon(byte[] report, int base, Output output) {
        int flag0 = 0;
        int flag1 = 0;
        int flag2 = 0;
        if (output.rumble() != null) {
            flag0 |= FLAG0_COMPATIBLE_VIBRATION | FLAG0_HAPTICS_SELECT;
            flag2 |= FLAG2_IMPROVED_RUMBLE;
            report[base + C_MOTOR_RIGHT] = (byte) output.rumble().right();
            report[base + C_MOTOR_LEFT] = (byte) output.rumble().left();
        }
        if (output.rightTrigger() != null) {
            flag0 |= FLAG0_RIGHT_TRIGGER;
            writeTrigger(report, base + C_RIGHT_TRIGGER, output.rightTrigger());
        }
        if (output.leftTrigger() != null) {
            flag0 |= FLAG0_LEFT_TRIGGER;
            writeTrigger(report, base + C_LEFT_TRIGGER, output.leftTrigger());
        }
        if (output.lightbar() != null) {
            flag1 |= FLAG1_LIGHTBAR;
            report[base + C_LIGHTBAR] = (byte) output.lightbar().red();
            report[base + C_LIGHTBAR + 1] = (byte) output.lightbar().green();
            report[base + C_LIGHTBAR + 2] = (byte) output.lightbar().blue();
        }
        if (output.playerLeds() != null) {
            flag1 |= FLAG1_PLAYER_LEDS;
            report[base + C_PLAYER_LEDS] = (byte) output.playerLeds().intValue();
        }
        if (output.micMuted() != null) {
            flag1 |= FLAG1_MIC_LED;
            report[base + C_MIC_LED] = (byte) (output.micMuted() ? 0x01 : 0x00);
        }
        report[base + C_FLAG0] = (byte) flag0;
        report[base + C_FLAG1] = (byte) flag1;
        report[base + C_FLAG2] = (byte) flag2;
    }

    private static void writeTrigger(byte[] report, int offset, Trigger trigger) {
        report[offset] = (byte) trigger.mode();
        System.arraycopy(trigger.parameters(), 0, report, offset + 1, TRIGGER_PARAMETERS);
    }

    private static void checkByte(String name, int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException(name + " muss 0..255 sein: " + value);
        }
    }
}
