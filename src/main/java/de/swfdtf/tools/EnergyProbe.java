package de.swfdtf.tools;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Energie-Sonde ({@code #5585}), der prüfbare Rechenteil. Berechnet den Energieverbrauch einer Szene in mWh auf
 * zwei Wegen: aus der Akkuentladung zwischen zwei {@code dumpsys battery}-Ständen und aus einer Leistungsreihe
 * in mW per Trapezintegration. Das Auslesen am Gerät und die Anzeige im Studio sind nicht enthalten.
 */
public final class EnergyProbe {

    private static final Pattern BATTERY_FIELD = Pattern.compile(
            "^\\s*(level|voltage|Charge counter):\\s*(\\d+)\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
    private static final double MILLIS_PER_HOUR = 3_600_000.0;

    private EnergyProbe() {
    }

    /**
     * Akkustand aus {@code dumpsys battery}.
     *
     * @param levelPercent            Ladestand in Prozent
     * @param voltageMilliVolt        Spannung in mV
     * @param chargeCounterMicroAmpHour Ladungszähler in µAh
     */
    public record BatterySnapshot(int levelPercent, int voltageMilliVolt, long chargeCounterMicroAmpHour) {
    }

    /**
     * Ein Leistungsmesswert.
     *
     * @param millis     Zeitpunkt in Millisekunden, streng aufsteigend in einer Reihe
     * @param milliwatts Leistungsaufnahme in mW
     */
    public record PowerSample(long millis, double milliwatts) {
    }

    /**
     * Energieverbrauch einer Szene.
     *
     * @param scene          Szenenname
     * @param milliWattHours verbrauchte Energie in mWh
     */
    public record SceneEnergy(String scene, double milliWattHours) {
    }

    /**
     * Liest Ladestand, Spannung und Ladungszähler aus der Ausgabe von {@code dumpsys battery}.
     *
     * @param dump Ausgabe des Befehls
     * @return gelesener Akkustand
     * @throws IllegalArgumentException wenn ein Feld fehlt oder keine Zahl ist
     */
    public static BatterySnapshot parseBatteryDump(String dump) {
        Objects.requireNonNull(dump, "dump");
        Long level = null;
        Long voltage = null;
        Long charge = null;
        Matcher matcher = BATTERY_FIELD.matcher(dump);
        while (matcher.find()) {
            String key = matcher.group(1).toLowerCase(Locale.ROOT);
            long value = Long.parseLong(matcher.group(2));
            switch (key) {
                case "level" -> level = value;
                case "voltage" -> voltage = value;
                default -> charge = value;
            }
        }
        if (level == null || voltage == null || charge == null) {
            throw new IllegalArgumentException("dumpsys battery ohne level, voltage oder Charge counter");
        }
        return new BatterySnapshot(level.intValue(), voltage.intValue(), charge);
    }

    /**
     * Energie aus der Akkuentladung: Ladungsverlust mal mittlere Spannung.
     *
     * @param start Akkustand am Anfang
     * @param end   Akkustand am Ende
     * @return verbrauchte Energie in mWh
     * @throws IllegalArgumentException wenn der Akku während der Messung geladen wurde
     */
    public static double dischargeMilliWattHours(BatterySnapshot start, BatterySnapshot end) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        long lostMicroAmpHours = start.chargeCounterMicroAmpHour() - end.chargeCounterMicroAmpHour();
        if (lostMicroAmpHours < 0) {
            throw new IllegalArgumentException("Akku wurde während der Messung geladen");
        }
        double meanVoltage = (start.voltageMilliVolt() + end.voltageMilliVolt()) / 2.0;
        // µAh · mV = nWh; durch 1e6 ergibt mWh.
        return lostMicroAmpHours * meanVoltage / 1_000_000.0;
    }

    /**
     * Energie aus einer Leistungsreihe per Trapezregel.
     *
     * @param samples mindestens zwei Messwerte mit streng aufsteigenden Zeitpunkten
     * @return verbrauchte Energie in mWh
     * @throws IllegalArgumentException wenn weniger als zwei Werte vorliegen oder die Zeit nicht aufsteigt
     */
    public static double integrateMilliWattHours(List<PowerSample> samples) {
        Objects.requireNonNull(samples, "samples");
        if (samples.size() < 2) {
            throw new IllegalArgumentException("Mindestens zwei Leistungswerte nötig");
        }
        double total = 0.0;
        for (int i = 1; i < samples.size(); i++) {
            PowerSample before = samples.get(i - 1);
            PowerSample after = samples.get(i);
            long deltaMillis = after.millis() - before.millis();
            if (deltaMillis <= 0) {
                throw new IllegalArgumentException("Zeitpunkte müssen streng aufsteigen");
            }
            total += (before.milliwatts() + after.milliwatts()) / 2.0 * deltaMillis / MILLIS_PER_HOUR;
        }
        return total;
    }

    /**
     * Energieverbrauch einer benannten Szene aus einer Leistungsreihe.
     *
     * @param scene   Szenenname
     * @param samples Leistungsreihe der Szene
     * @return Ergebnis der Szene
     */
    public static SceneEnergy measureScene(String scene, List<PowerSample> samples) {
        Objects.requireNonNull(scene, "scene");
        return new SceneEnergy(scene, integrateMilliWattHours(samples));
    }
}
