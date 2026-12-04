package de.swfdtf.world;

import de.swfdtf.math.Vec3;

/**
 * Physikalisch motivierter Sonnen- und Mondbahn-Solver mit Kopplung an Richtungslicht, Schattenkaskaden und Ambient
 * ({@code #3842}).
 *
 * <p><b>Modell:</b> Die Sonne läuft auf der Ekliptik (ekliptikale Länge aus dem Tag des Jahres, Schiefe 23,44°);
 * Deklination und Rektaszension liefern zusammen mit dem Stundenwinkel (Ortszeit) und dem Breitengrad die Richtung im
 * lokalen Horizontsystem. Der Mond folgt der Sonne mit der Elongation seines synodischen Alters und einer Bahnneigung
 * von 5,145°; seine Beleuchtung ist {@code (1 − cos Elongation) / 2}. Zeitrefraktion, Zeitgleichung und
 * Mondparallaxe werden vernachlässigt.</p>
 *
 * <p><b>Gimbal-Lock-frei:</b> Alle Richtungen entstehen direkt als Einheitsvektoren (Ost, oben, Nord) aus
 * Skalarprodukten von Sinus/Kosinus – Azimut/Elevation mit {@code atan2} werden nirgends verwendet. Die Schatten-Basis
 * ({@link SkyState#shadowRight()}, {@link SkyState#shadowUp()}) nutzt eine singularitätsfreie Orthonormalbasis, deren
 * einzige Singularität bei Licht aus dem Boden liegt; die Schattenrichtung zeigt jedoch stets nach oben.</p>
 *
 * <p>Koordinaten: {@code +X} Ost, {@code +Y} oben, {@code +Z} Nord. Alle Ausgaben sind stetige Funktionen der Zeit.</p>
 */
public final class AstronomyCycle {

    /** Dämmerungsphase nach Sonnenhöhe. */
    public enum TwilightPhase {
        /** Sonne über dem Horizont. */
        DAY,
        /** Bürgerliche Dämmerung (0° bis −6°). */
        CIVIL,
        /** Nautische Dämmerung (−6° bis −12°). */
        NAUTICAL,
        /** Astronomische Dämmerung (−12° bis −18°). */
        ASTRONOMICAL,
        /** Nacht (unter −18°). */
        NIGHT
    }

    /**
     * Zustand des Himmels zu einem Zeitpunkt.
     *
     * @param sunDirection      Einheitsvektor zur Sonne (Horizontsystem)
     * @param moonDirection     Einheitsvektor zum Mond
     * @param sunElevation      Sonnenhöhe in Radiant ({@code -π/2..π/2})
     * @param moonElevation     Mondhöhe in Radiant
     * @param moonIllumination  beleuchteter Anteil der Mondscheibe ({@code 0..1})
     * @param twilight          Dämmerungsphase
     * @param shadowDirection   Einheitsvektor zur dominanten Lichtquelle für Schatten (stets {@code y > 0})
     * @param shadowRight       Rechts-Achse der Schattenkaskaden-Lichtansicht
     * @param shadowUp          Oben-Achse der Schattenkaskaden-Lichtansicht
     * @param shadowElevation   Höhenwinkel der Schattenrichtung in Radiant (für Kaskaden-Splits)
     * @param cascadeStretch    Schattenlängenfaktor {@code 1 / sin(Höhe)} (begrenzt auf 20)
     * @param lightRadiance     Richtungslicht (Farbe × Intensität, stetig; Sonne + Mond)
     * @param ambientIntensity  Ambient-Intensität ({@code 0..1})
     */
    public record SkyState(Vec3 sunDirection, Vec3 moonDirection, double sunElevation, double moonElevation,
                           double moonIllumination, TwilightPhase twilight, Vec3 shadowDirection, Vec3 shadowRight,
                           Vec3 shadowUp, double shadowElevation, double cascadeStretch, Vec3 lightRadiance,
                           double ambientIntensity) {

        /**
         * Intensität des Richtungslichts.
         *
         * @return größte Komponente von {@link #lightRadiance()}
         */
        public double lightIntensity() {
            return Math.max(lightRadiance.x(), Math.max(lightRadiance.y(), lightRadiance.z()));
        }

        /**
         * Normierte Lichtfarbe (Mondfarbe bei verschwindender Intensität).
         *
         * @return Farbe mit größter Komponente {@code 1}
         */
        public Vec3 lightColor() {
            double i = lightIntensity();
            return i < 1e-9 ? MOON_COLOR : lightRadiance.scale(1.0 / i);
        }
    }

    /** Länge des synodischen Monats in Tagen. */
    public static final double SYNODIC_MONTH_DAYS = 29.530588;

    private static final double OBLIQUITY = Math.toRadians(23.44);
    private static final double MOON_INCLINATION = Math.toRadians(5.145);
    private static final double SIDEREAL_MONTH_DAYS = 27.321662;
    private static final double YEAR_DAYS = 365.2422;
    private static final Vec3 MOON_COLOR = new Vec3(0.55, 0.65, 1.0);
    private static final Vec3 HORIZON_SUN = new Vec3(1.0, 0.45, 0.2);
    private static final Vec3 HIGH_SUN = new Vec3(1.0, 0.96, 0.9);
    private static final double MOON_PEAK = 0.12;

    private final double sinLat;
    private final double cosLat;
    private final double newMoonDay;

    /**
     * Erzeugt den Solver.
     *
     * @param latitudeDegrees Breitengrad in Grad ({@code -90..90})
     * @param newMoonDay      Tag des Jahres (kontinuierlich), an dem Neumond ist
     */
    public AstronomyCycle(double latitudeDegrees, double newMoonDay) {
        if (!(latitudeDegrees >= -90.0 && latitudeDegrees <= 90.0)) {
            throw new IllegalArgumentException("latitude out of range");
        }
        double lat = Math.toRadians(latitudeDegrees);
        this.sinLat = Math.sin(lat);
        this.cosLat = Math.cos(lat);
        this.newMoonDay = newMoonDay;
    }

    /**
     * Erzeugt den Solver mit Neumond am Tag 0.
     *
     * @param latitudeDegrees Breitengrad in Grad
     */
    public AstronomyCycle(double latitudeDegrees) {
        this(latitudeDegrees, 0.0);
    }

    /**
     * Berechnet den Himmelszustand.
     *
     * @param dayOfYear Tag des Jahres ({@code 1} = 1. Januar; Bruchteile erlaubt)
     * @param hour      Ortszeit in Stunden ({@code 12} = Sonnenhöchststand, außerhalb {@code 0..24} erlaubt)
     * @return Himmelszustand
     */
    public SkyState evaluate(double dayOfYear, double hour) {
        double time = dayOfYear + hour / 24.0;
        double lambdaSun = 2.0 * Math.PI * (time - 80.0) / YEAR_DAYS;
        double sinDecSun = Math.sin(OBLIQUITY) * Math.sin(lambdaSun);
        double decSun = Math.asin(sinDecSun);
        double raSun = Math.atan2(Math.cos(OBLIQUITY) * Math.sin(lambdaSun), Math.cos(lambdaSun));
        double hourAngleSun = Math.toRadians((hour - 12.0) * 15.0);
        double sidereal = hourAngleSun + raSun;

        Vec3 sun = direction(decSun, hourAngleSun);

        double elongation = 2.0 * Math.PI * (time - newMoonDay) / SYNODIC_MONTH_DAYS;
        double lambdaMoon = lambdaSun + elongation;
        double betaMoon = MOON_INCLINATION * Math.sin(2.0 * Math.PI * time / SIDEREAL_MONTH_DAYS);
        double sinDecMoon = Math.sin(betaMoon) * Math.cos(OBLIQUITY)
                + Math.cos(betaMoon) * Math.sin(OBLIQUITY) * Math.sin(lambdaMoon);
        double decMoon = Math.asin(Math.max(-1.0, Math.min(1.0, sinDecMoon)));
        double raMoon = Math.atan2(Math.sin(lambdaMoon) * Math.cos(betaMoon) * Math.cos(OBLIQUITY)
                - Math.sin(betaMoon) * Math.sin(OBLIQUITY), Math.cos(lambdaMoon) * Math.cos(betaMoon));
        Vec3 moon = direction(decMoon, sidereal - raMoon);
        double illumination = (1.0 - Math.cos(elongation)) / 2.0;

        double sunElev = Math.asin(clamp(sun.y()));
        double moonElev = Math.asin(clamp(moon.y()));
        double sunDeg = Math.toDegrees(sunElev);
        double moonDeg = Math.toDegrees(moonElev);

        TwilightPhase phase = sunDeg >= 0.0 ? TwilightPhase.DAY
                : sunDeg >= -6.0 ? TwilightPhase.CIVIL
                : sunDeg >= -12.0 ? TwilightPhase.NAUTICAL
                : sunDeg >= -18.0 ? TwilightPhase.ASTRONOMICAL : TwilightPhase.NIGHT;

        // Schattenrichtung: Sonne und Mond (jeweils an den Horizont gespiegelt, damit y >= 0) stetig überblendet;
        // ein Zenit-Anteil verhindert Auslöschung, wenn beide gegenüber am Horizont stehen.
        double wSun = smoothstep(-8.0, 4.0, sunDeg);
        Vec3 sunUp = new Vec3(sun.x(), Math.abs(sun.y()), sun.z());
        Vec3 moonUp = new Vec3(moon.x(), Math.abs(moon.y()), moon.z());
        double bump = 4.0 * wSun * (1.0 - wSun);
        Vec3 blended = sunUp.scale(wSun).add(moonUp.scale(1.0 - wSun)).add(new Vec3(0.0, 0.6 * bump, 0.0));
        Vec3 shadow = blended.normalize();
        double shadowElev = Math.asin(clamp(shadow.y()));
        double stretch = Math.min(20.0, 1.0 / Math.max(1e-9, Math.sin(shadowElev)));
        Vec3[] basis = basis(shadow);

        double sunIntensity = smoothstep(-4.0, 8.0, sunDeg);
        Vec3 sunColor = lerp(HORIZON_SUN, HIGH_SUN, smoothstep(0.0, 25.0, sunDeg));
        double moonIntensity = MOON_PEAK * illumination * smoothstep(0.0, 8.0, moonDeg)
                * (1.0 - smoothstep(0.0, 10.0, sunDeg));
        Vec3 radiance = sunColor.scale(sunIntensity).add(MOON_COLOR.scale(moonIntensity));

        double sky = smoothstep(-18.0, 10.0, sunDeg);
        double moonAmbient = 0.08 * illumination * smoothstep(-2.0, 8.0, moonDeg) * (1.0 - sky);
        double ambient = 0.04 + 0.92 * sky + moonAmbient;

        return new SkyState(sun, moon, sunElev, moonElev, illumination, phase, shadow, basis[0], basis[1], shadowElev,
                stretch, radiance, ambient);
    }

    /** Einheitsvektor (Ost, oben, Nord) aus Deklination und Stundenwinkel. */
    private Vec3 direction(double declination, double hourAngle) {
        double sd = Math.sin(declination);
        double cd = Math.cos(declination);
        double east = -cd * Math.sin(hourAngle);
        double north = sd * cosLat - cd * Math.cos(hourAngle) * sinLat;
        double up = sd * sinLat + cd * Math.cos(hourAngle) * cosLat;
        return new Vec3(east, up, north).normalize();
    }

    /**
     * Singularitätsfreie Orthonormalbasis zu einer Richtung nach oben (Duff et al., Pol = +Y).
     *
     * @param n Einheitsvektor
     * @return {@code {right, up}}
     */
    static Vec3[] basis(Vec3 n) {
        // Zyklische Permutation (X, Y, Z) = (nz, nx, ny): Pol = Y der Welt.
        double x = n.z();
        double y = n.x();
        double z = n.y();
        double s = z >= 0.0 ? 1.0 : -1.0;
        double a = -1.0 / (s + z);
        double b = x * y * a;
        double[] b1 = {1.0 + s * x * x * a, s * b, -s * x};
        double[] b2 = {b, s + y * y * a, -y};
        return new Vec3[] {new Vec3(b1[1], b1[2], b1[0]), new Vec3(b2[1], b2[2], b2[0])};
    }

    private static double clamp(double v) {
        return Math.max(-1.0, Math.min(1.0, v));
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - e0) / (e1 - e0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return a.scale(1.0 - t).add(b.scale(t));
    }
}
