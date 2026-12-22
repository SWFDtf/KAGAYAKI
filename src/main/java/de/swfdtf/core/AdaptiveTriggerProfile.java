package de.swfdtf.core;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * DualSense-Adaptive-Trigger-Profil mit Serialisierung in den 11-Byte-Parameterblock je Trigger ({@code #2429}).
 *
 * <p>Byte 0 ist der Effektmodus, Bytes 1–10 die Parameter, wie sie im Output-Report für L2 bzw. R2 stehen
 * (Layout nach der verbreiteten Reverse-Engineering-Referenz „TriggerEffectGenerator“). Positionen sind die zehn
 * Trigger-Zonen {@code [0..9]}, Kräfte/Amplituden {@code [0..8]} ({@code 0} = keine Kraft). Profile sind
 * unveränderlich; {@link Controller} ist die Zustandsmaschine pro Gamepad, die das aktive Profil je Trigger hält
 * und nur bei Änderung einen neuen Parameterblock zum Senden meldet.</p>
 */
public final class AdaptiveTriggerProfile {

    /** Länge eines Parameterblocks in Bytes. */
    public static final int PARAMETER_BYTES = 11;
    /** Anzahl der Trigger-Zonen. */
    public static final int ZONES = 10;

    private static final int MODE_OFF = 0x05;
    private static final int MODE_FEEDBACK = 0x21;
    private static final int MODE_WEAPON = 0x25;
    private static final int MODE_VIBRATION = 0x26;

    /** Effektmodi. */
    public enum Mode {
        /** Kein Widerstand. */
        OFF,
        /** Konstanter Widerstand ab einer Startzone. */
        FEEDBACK,
        /** Abzugs-Widerstand zwischen Start- und Endzone, der danach „durchbricht“. */
        WEAPON,
        /** Vibration ab einer Startzone. */
        VIBRATION,
        /** Linear interpolierter Widerstand zwischen zwei Zonen. */
        SLOPE_FEEDBACK,
        /** Vibration mit eigener Amplitude je Zone. */
        MULTI_POS_VIBRATION
    }

    /** Die beiden adaptiven Trigger. */
    public enum Trigger {
        /** Linker Trigger. */
        L2,
        /** Rechter Trigger. */
        R2
    }

    private final Mode mode;
    private final byte[] parameters;

    private AdaptiveTriggerProfile(Mode mode, byte[] parameters) {
        this.mode = mode;
        this.parameters = parameters;
    }

    /**
     * Profil ohne Effekt.
     *
     * @return {@code OFF}-Profil
     */
    public static AdaptiveTriggerProfile off() {
        byte[] out = new byte[PARAMETER_BYTES];
        out[0] = MODE_OFF;
        return new AdaptiveTriggerProfile(Mode.OFF, out);
    }

    /**
     * Konstanter Widerstand ab {@code startZone}.
     *
     * @param startZone Startzone {@code [0..9]}
     * @param force     Kraft {@code [0..8]}, {@code 0} ergibt {@link #off()}
     * @return Profil
     */
    public static AdaptiveTriggerProfile feedback(int startZone, int force) {
        check(startZone, 0, ZONES - 1, "startZone");
        check(force, 0, 8, "force");
        if (force == 0) {
            return off();
        }
        int[] forces = new int[ZONES];
        Arrays.fill(forces, startZone, ZONES, force);
        return new AdaptiveTriggerProfile(Mode.FEEDBACK, zoneBlock(MODE_FEEDBACK, forces, 0));
    }

    /**
     * Abzugs-Widerstand: Kraft zwischen Snap-Zonen {@code startZone..endZone}.
     *
     * @param startZone Startzone {@code [2..7]}
     * @param endZone   Endzone {@code [startZone+1..8]}
     * @param force     Kraft {@code [0..8]}, {@code 0} ergibt {@link #off()}
     * @return Profil
     */
    public static AdaptiveTriggerProfile weapon(int startZone, int endZone, int force) {
        check(startZone, 2, 7, "startZone");
        check(endZone, startZone + 1, 8, "endZone");
        check(force, 0, 8, "force");
        if (force == 0) {
            return off();
        }
        int zones = (1 << startZone) | (1 << endZone);
        byte[] out = new byte[PARAMETER_BYTES];
        out[0] = MODE_WEAPON;
        out[1] = (byte) zones;
        out[2] = (byte) (zones >>> 8);
        out[3] = (byte) (force - 1);
        return new AdaptiveTriggerProfile(Mode.WEAPON, out);
    }

    /**
     * Vibration ab {@code startZone}.
     *
     * @param startZone Startzone {@code [0..9]}
     * @param amplitude Amplitude {@code [0..8]}
     * @param frequency Frequenz in Hz {@code [0..255]}; Amplitude oder Frequenz {@code 0} ergibt {@link #off()}
     * @return Profil
     */
    public static AdaptiveTriggerProfile vibration(int startZone, int amplitude, int frequency) {
        check(startZone, 0, ZONES - 1, "startZone");
        check(amplitude, 0, 8, "amplitude");
        check(frequency, 0, 255, "frequency");
        if (amplitude == 0 || frequency == 0) {
            return off();
        }
        int[] amplitudes = new int[ZONES];
        Arrays.fill(amplitudes, startZone, ZONES, amplitude);
        return new AdaptiveTriggerProfile(Mode.VIBRATION, zoneBlock(MODE_VIBRATION, amplitudes, frequency));
    }

    /**
     * Linear zwischen zwei Zonen interpolierter Widerstand; jenseits von {@code endZone} gilt {@code endForce}.
     *
     * @param startZone  Startzone {@code [0..8]}
     * @param endZone    Endzone {@code [startZone+1..9]}
     * @param startForce Kraft an der Startzone {@code [1..8]}
     * @param endForce   Kraft an der Endzone {@code [1..8]}
     * @return Profil
     */
    public static AdaptiveTriggerProfile slopeFeedback(int startZone, int endZone, int startForce, int endForce) {
        check(startZone, 0, ZONES - 2, "startZone");
        check(endZone, startZone + 1, ZONES - 1, "endZone");
        check(startForce, 1, 8, "startForce");
        check(endForce, 1, 8, "endForce");
        double slope = (double) (endForce - startForce) / (endZone - startZone);
        int[] forces = new int[ZONES];
        for (int zone = startZone; zone < ZONES; zone++) {
            forces[zone] = zone <= endZone ? (int) Math.rint(startForce + slope * (zone - startZone)) : endForce;
        }
        return new AdaptiveTriggerProfile(Mode.SLOPE_FEEDBACK, zoneBlock(MODE_FEEDBACK, forces, 0));
    }

    /**
     * Vibration mit individueller Amplitude je Zone.
     *
     * @param frequency  Frequenz in Hz {@code [0..255]}
     * @param amplitudes zehn Amplituden {@code [0..8]}; nur Nullen oder Frequenz {@code 0} ergeben {@link #off()}
     * @return Profil
     */
    public static AdaptiveTriggerProfile multiPosVibration(int frequency, int... amplitudes) {
        check(frequency, 0, 255, "frequency");
        if (Objects.requireNonNull(amplitudes, "amplitudes").length != ZONES) {
            throw new IllegalArgumentException("Es werden genau " + ZONES + " Amplituden erwartet");
        }
        boolean any = false;
        for (int amplitude : amplitudes) {
            check(amplitude, 0, 8, "amplitude");
            any |= amplitude > 0;
        }
        if (!any || frequency == 0) {
            return off();
        }
        return new AdaptiveTriggerProfile(Mode.MULTI_POS_VIBRATION,
                zoneBlock(MODE_VIBRATION, amplitudes.clone(), frequency));
    }

    /**
     * Effektmodus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Serialisiert das Profil in den Parameterblock.
     *
     * @return Kopie der 11 Parameterbytes (Byte 0 = Moduscode)
     */
    public byte[] toBytes() {
        return parameters.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AdaptiveTriggerProfile profile && profile.mode == mode
                && Arrays.equals(profile.parameters, parameters);
    }

    @Override
    public int hashCode() {
        return 31 * mode.hashCode() + Arrays.hashCode(parameters);
    }

    @Override
    public String toString() {
        StringBuilder hex = new StringBuilder(mode.name()).append('[');
        for (int i = 0; i < parameters.length; i++) {
            hex.append(i == 0 ? "" : " ").append(String.format(Locale.ROOT, "%02X", parameters[i] & 0xFF));
        }
        return hex.append(']').toString();
    }

    /** Kodiert 3-Bit-Stärken je aktiver Zone (Feedback/Vibration-Layout). */
    private static byte[] zoneBlock(int modeCode, int[] strengths, int frequency) {
        int activeZones = 0;
        long strengthZones = 0L;
        for (int zone = 0; zone < ZONES; zone++) {
            if (strengths[zone] > 0) {
                strengthZones |= (long) ((strengths[zone] - 1) & 0x07) << (3 * zone);
                activeZones |= 1 << zone;
            }
        }
        byte[] out = new byte[PARAMETER_BYTES];
        out[0] = (byte) modeCode;
        out[1] = (byte) activeZones;
        out[2] = (byte) (activeZones >>> 8);
        out[3] = (byte) strengthZones;
        out[4] = (byte) (strengthZones >>> 8);
        out[5] = (byte) (strengthZones >>> 16);
        out[6] = (byte) (strengthZones >>> 24);
        if (modeCode == MODE_VIBRATION) {
            out[9] = (byte) frequency;
        }
        return out;
    }

    private static void check(int value, int min, int max, String name) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " muss in [" + min + ".." + max + "] liegen: " + value);
        }
    }

    /**
     * Zustandsmaschine der beiden Trigger eines Gamepads: hält das aktive Profil je Trigger und meldet
     * Änderungen, damit nur geänderte Parameterblöcke an den Controller gesendet werden.
     */
    public static final class Controller {

        private final AdaptiveTriggerProfile[] active = {off(), off()};
        private final boolean[] dirty = {true, true};

        /**
         * Erzeugt einen Controller mit beiden Triggern im Zustand {@code OFF} (beide zum Senden markiert).
         */
        public Controller() {
        }

        /**
         * Wendet ein Profil auf einen Trigger an.
         *
         * @param trigger Trigger
         * @param profile neues Profil
         * @return {@code true}, wenn sich der Zustand geändert hat
         */
        public boolean apply(Trigger trigger, AdaptiveTriggerProfile profile) {
            Objects.requireNonNull(profile, "profile");
            int index = trigger.ordinal();
            if (active[index].equals(profile)) {
                return false;
            }
            active[index] = profile;
            dirty[index] = true;
            return true;
        }

        /**
         * Aktives Profil eines Triggers.
         *
         * @param trigger Trigger
         * @return Profil
         */
        public AdaptiveTriggerProfile active(Trigger trigger) {
            return active[trigger.ordinal()];
        }

        /**
         * Parameterblock des aktiven Profils.
         *
         * @param trigger Trigger
         * @return 11 Bytes
         */
        public byte[] parameterBytes(Trigger trigger) {
            return active[trigger.ordinal()].toBytes();
        }

        /**
         * Ob seit dem letzten {@link #markSent} eine Änderung zu senden ist.
         *
         * @param trigger Trigger
         * @return {@code true}, wenn der Block gesendet werden muss
         */
        public boolean needsSend(Trigger trigger) {
            return dirty[trigger.ordinal()];
        }

        /**
         * Quittiert das Senden eines Blocks.
         *
         * @param trigger Trigger
         */
        public void markSent(Trigger trigger) {
            dirty[trigger.ordinal()] = false;
        }
    }
}
