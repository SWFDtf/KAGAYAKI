package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyCelestialTest {

    @Test
    void julianDateMatchesTheJ2000Epoch() {
        assertEquals(2451545.0, SkyCelestial.julianDate(2000, 1, 1, 12, 0), 1e-9);
    }

    @Test
    void polarisAltitudeFollowsTheLatitudeAcrossTheDay() {
        double jd = SkyCelestial.julianDate(2026, 12, 23, 0, 0);
        for (double lat : new double[] {20.0, 40.0, 60.0, 80.0}) {
            for (int hour = 0; hour < 24; hour++) {
                SkyCelestial.AltAz polaris = SkyCelestial.polaris(lat, 9.0, jd + hour / 24.0);
                assertTrue(Math.abs(polaris.altitudeDeg() - lat) < 1.0,
                        "Polarhöhe " + polaris.altitudeDeg() + " bei Breite " + lat + " um " + hour + " Uhr");
            }
        }
    }

    @Test
    void polarisStaysNearTheNorthPoleOfTheSky() {
        double jd = SkyCelestial.julianDate(2026, 12, 23, 0, 0);
        for (int hour = 0; hour < 24; hour++) {
            double az = SkyCelestial.polaris(45.0, 9.0, jd + hour / 24.0).azimuthDeg();
            assertTrue(Math.min(az, 360.0 - az) < 2.0, "Polarstern-Azimut " + az);
        }
    }

    @Test
    void siderealTimeAdvancesByAboutOneDegreePerSolarDay() {
        double jd = SkyCelestial.julianDate(2026, 12, 23, 0, 0);
        double first = SkyCelestial.localSiderealDeg(jd, 0.0);
        double next = SkyCelestial.localSiderealDeg(jd + 1.0, 0.0);
        double delta = ((next - first) % 360.0 + 360.0) % 360.0;
        assertEquals(0.9856, delta, 0.001);
    }

    @Test
    void moonIlluminationIsZeroAtNewMoonAndOneAtFullMoon() {
        assertEquals(0.0, SkyCelestial.moonIllumination(SkyCelestial.NEW_MOON_EPOCH_JD), 1e-9);
        double fullMoon = SkyCelestial.NEW_MOON_EPOCH_JD + SkyCelestial.SYNODIC_MONTH_DAYS / 2.0;
        assertEquals(1.0, SkyCelestial.moonIllumination(fullMoon), 1e-9);
        double quarter = SkyCelestial.NEW_MOON_EPOCH_JD + SkyCelestial.SYNODIC_MONTH_DAYS / 4.0;
        assertEquals(0.5, SkyCelestial.moonIllumination(quarter), 1e-9);
    }

    @Test
    void moonAgeIsNormalizedIntoOneMonth() {
        double age = SkyCelestial.moonAgeDays(SkyCelestial.NEW_MOON_EPOCH_JD - 1.0);
        assertEquals(SkyCelestial.SYNODIC_MONTH_DAYS - 1.0, age, 1e-9);
    }
}
