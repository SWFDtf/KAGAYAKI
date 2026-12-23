package de.swfdtf.graphics;

/**
 * Himmelsmodell für den Nachthimmel ({@code #1772}, CPU): Polarstern-Höhe und -Azimut aus Breitengrad, Datum und
 * Uhrzeit sowie die Mondphase als Beleuchtungsanteil. Die Winkel gelten im Horizontsystem (Azimut von Nord über Ost).
 */
public final class SkyCelestial {

    /** Rektaszension des Polarsterns in Grad (Epoche J2000). */
    public static final double POLARIS_RA_DEG = 37.9546;

    /** Deklination des Polarsterns in Grad (Epoche J2000). */
    public static final double POLARIS_DEC_DEG = 89.2641;

    /** Mittlere synodische Monatslänge in Tagen. */
    public static final double SYNODIC_MONTH_DAYS = 29.530588853;

    /** Julianisches Datum eines Neumonds (6. Januar 2000), Referenz für die Mondphase. */
    public static final double NEW_MOON_EPOCH_JD = 2451550.1;

    private SkyCelestial() {
    }

    /**
     * Horizontkoordinaten eines Himmelskörpers.
     *
     * @param altitudeDeg Höhe über dem Horizont in Grad
     * @param azimuthDeg  Azimut von Nord über Ost in Grad, normiert auf {@code [0, 360)}
     */
    public record AltAz(double altitudeDeg, double azimuthDeg) {
    }

    /**
     * Berechnet das julianische Datum (UT) eines gregorianischen Datums.
     *
     * @param year   Jahr
     * @param month  Monat {@code 1..12}
     * @param day    Tag {@code 1..31}
     * @param hour   Stunde {@code 0..23}
     * @param minute Minute {@code 0..59}
     * @return julianisches Datum
     */
    public static double julianDate(int year, int month, int day, int hour, int minute) {
        int a = (14 - month) / 12;
        int y = year + 4800 - a;
        int m = month + 12 * a - 3;
        long dayNumber = day + (153L * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045;
        return dayNumber + (hour - 12) / 24.0 + minute / 1440.0;
    }

    /**
     * Berechnet die lokale Sternzeit.
     *
     * @param jd           julianisches Datum (UT)
     * @param longitudeDeg geografische Länge in Grad, Osten positiv
     * @return lokale Sternzeit in Grad, normiert auf {@code [0, 360)}
     */
    public static double localSiderealDeg(double jd, double longitudeDeg) {
        double gmst = 280.46061837 + 360.98564736629 * (jd - 2451545.0);
        return normalize360(gmst + longitudeDeg);
    }

    /**
     * Wandelt äquatoriale Koordinaten in Horizontkoordinaten um.
     *
     * @param raDeg     Rektaszension in Grad
     * @param decDeg    Deklination in Grad
     * @param latDeg    Beobachterbreite in Grad
     * @param lstDeg    lokale Sternzeit in Grad
     * @return Höhe und Azimut
     */
    public static AltAz toHorizontal(double raDeg, double decDeg, double latDeg, double lstDeg) {
        double hourAngle = Math.toRadians(lstDeg - raDeg);
        double dec = Math.toRadians(decDeg);
        double lat = Math.toRadians(latDeg);
        double sinAlt = Math.sin(dec) * Math.sin(lat) + Math.cos(dec) * Math.cos(lat) * Math.cos(hourAngle);
        double altitude = Math.toDegrees(Math.asin(Math.clamp(sinAlt, -1.0, 1.0)));
        double y = -Math.cos(dec) * Math.sin(hourAngle);
        double x = Math.sin(dec) * Math.cos(lat) - Math.cos(dec) * Math.sin(lat) * Math.cos(hourAngle);
        return new AltAz(altitude, normalize360(Math.toDegrees(Math.atan2(y, x))));
    }

    /**
     * Berechnet Höhe und Azimut des Polarsterns für Breite, Länge und Zeitpunkt.
     *
     * @param latDeg       Beobachterbreite in Grad
     * @param lonDeg       geografische Länge in Grad, Osten positiv
     * @param jd           julianisches Datum (UT)
     * @return Horizontkoordinaten des Polarsterns
     */
    public static AltAz polaris(double latDeg, double lonDeg, double jd) {
        return toHorizontal(POLARIS_RA_DEG, POLARIS_DEC_DEG, latDeg, localSiderealDeg(jd, lonDeg));
    }

    /**
     * Liefert das Mondalter seit dem Referenz-Neumond.
     *
     * @param jd julianisches Datum (UT)
     * @return Alter in Tagen, normiert auf {@code [0, SYNODIC_MONTH_DAYS)}
     */
    public static double moonAgeDays(double jd) {
        double age = (jd - NEW_MOON_EPOCH_JD) % SYNODIC_MONTH_DAYS;
        return age < 0.0 ? age + SYNODIC_MONTH_DAYS : age;
    }

    /**
     * Liefert den beleuchteten Mondanteil: {@code 0} bei Neumond, {@code 1} bei Vollmond.
     *
     * @param jd julianisches Datum (UT)
     * @return Beleuchtungsanteil in {@code [0, 1]}
     */
    public static double moonIllumination(double jd) {
        double phase = moonAgeDays(jd) / SYNODIC_MONTH_DAYS;
        return (1.0 - Math.cos(2.0 * Math.PI * phase)) / 2.0;
    }

    private static double normalize360(double degrees) {
        double r = degrees % 360.0;
        return r < 0.0 ? r + 360.0 : r;
    }
}
