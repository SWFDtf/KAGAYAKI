package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import de.swfdtf.world.AstronomyCycle.SkyState;
import de.swfdtf.world.AstronomyCycle.TwilightPhase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tag-/Nacht-Astronomie-Zyklus ({@code #3842}): stetige, flackerfreie Schattenvektoren, korrekte Dämmerung und kein
 * Gimbal-Lock im Zenit.
 */
class AstronomyCycleTest {

    private static double angleDegrees(Vec3 a, Vec3 b) {
        double d = Math.max(-1.0, Math.min(1.0, a.dot(b)));
        return Math.toDegrees(Math.acos(d));
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
    }

    @Test
    void twentyFourHourTimelapseHasContinuousShadowVectorsAtAllLatitudesAndSeasons() {
        double[] latitudes = {0.0, 23.44, 48.0, -35.0, 66.0, 89.0};
        double[] days = {1.0, 80.0, 171.0, 266.0, 355.0};
        double maxShadowStep = 0.0;
        double maxSunStep = 0.0;
        double maxBasisStep = 0.0;
        for (double lat : latitudes) {
            for (double newMoon : new double[] {0.0, 14.77}) {
                AstronomyCycle cycle = new AstronomyCycle(lat, newMoon);
                for (double day : days) {
                    SkyState prev = cycle.evaluate(day, 0.0);
                    for (int step = 1; step <= 8640; step++) {
                        SkyState cur = cycle.evaluate(day, step * 10.0 / 3600.0);
                        assertTrue(finite(cur.shadowDirection()) && finite(cur.shadowRight())
                                && finite(cur.shadowUp()), "lat=" + lat + " day=" + day + " step=" + step);
                        assertTrue(cur.shadowDirection().y() > 0.0);
                        maxShadowStep = Math.max(maxShadowStep, angleDegrees(prev.shadowDirection(),
                                cur.shadowDirection()));
                        maxSunStep = Math.max(maxSunStep, angleDegrees(prev.sunDirection(), cur.sunDirection()));
                        maxBasisStep = Math.max(maxBasisStep, angleDegrees(prev.shadowRight(), cur.shadowRight()));
                        prev = cur;
                    }
                }
            }
        }
        System.out.printf("[#3842] max Schattenvektor-Sprung je 10 s: %.4f deg, Sonne %.4f deg, Basis %.4f deg%n",
                maxShadowStep, maxSunStep, maxBasisStep);
        assertTrue(maxSunStep < 0.05, "Sonne " + maxSunStep);
        assertTrue(maxShadowStep < 2.0, "Schatten " + maxShadowStep);
        assertTrue(maxBasisStep < 3.0, "Basis " + maxBasisStep);
    }

    @Test
    void sunPassingTheZenithHasNoGimbalLock() {
        AstronomyCycle cycle = new AstronomyCycle(23.44);
        SkyState noon = cycle.evaluate(171.0, 12.0);
        assertTrue(Math.toDegrees(noon.sunElevation()) > 89.9, "Zenit: " + Math.toDegrees(noon.sunElevation()));
        SkyState prev = null;
        double maxStep = 0.0;
        for (int s = -1800; s <= 1800; s++) {
            SkyState cur = cycle.evaluate(171.0, 12.0 + s / 3600.0);
            assertTrue(finite(cur.sunDirection()) && finite(cur.shadowRight()) && finite(cur.shadowUp()));
            assertEquals(1.0, cur.shadowRight().length(), 1e-9);
            assertEquals(1.0, cur.shadowUp().length(), 1e-9);
            assertEquals(0.0, cur.shadowRight().dot(cur.shadowUp()), 1e-9);
            assertEquals(0.0, cur.shadowRight().dot(cur.shadowDirection()), 1e-9);
            assertEquals(0.0, cur.shadowUp().dot(cur.shadowDirection()), 1e-9);
            if (prev != null) {
                maxStep = Math.max(maxStep, angleDegrees(prev.sunDirection(), cur.sunDirection()));
                assertTrue(angleDegrees(prev.shadowRight(), cur.shadowRight()) < 0.02, "Basis springt im Zenit");
                assertTrue(angleDegrees(prev.shadowDirection(), cur.shadowDirection()) < 0.01);
            }
            prev = cur;
        }
        assertTrue(maxStep < 0.0045, "Sonne bewegt sich mit 15 Grad/h: " + maxStep);
    }

    @Test
    void twilightPhasesFollowTheCorrectOrderOverOneDay() {
        AstronomyCycle cycle = new AstronomyCycle(48.0, 80.0);
        List<TwilightPhase> sequence = new ArrayList<>();
        for (int m = 0; m < 24 * 60; m++) {
            TwilightPhase p = cycle.evaluate(80.0, m / 60.0).twilight();
            if (sequence.isEmpty() || sequence.get(sequence.size() - 1) != p) {
                sequence.add(p);
            }
        }
        assertEquals(List.of(TwilightPhase.NIGHT, TwilightPhase.ASTRONOMICAL, TwilightPhase.NAUTICAL,
                TwilightPhase.CIVIL, TwilightPhase.DAY, TwilightPhase.CIVIL, TwilightPhase.NAUTICAL,
                TwilightPhase.ASTRONOMICAL, TwilightPhase.NIGHT), sequence);
    }

    @Test
    void ambientAndLightTransitionSmoothlyThroughDawnAndDusk() {
        AstronomyCycle cycle = new AstronomyCycle(48.0, 80.0);
        double prevAmbient = -1.0;
        double maxAmbientStep = 0.0;
        double maxLightStep = 0.0;
        Vec3 prevLight = null;
        for (int s = 0; s <= 8640; s++) {
            SkyState st = cycle.evaluate(80.0, s * 10.0 / 3600.0);
            double hour = s * 10.0 / 3600.0;
            if (prevAmbient >= 0.0) {
                double diff = st.ambientIntensity() - prevAmbient;
                maxAmbientStep = Math.max(maxAmbientStep, Math.abs(diff));
                if (hour <= 12.0) {
                    assertTrue(diff >= -0.003, "Ambient steigt bis Mittag (" + hour + " h): " + diff);
                } else {
                    assertTrue(diff <= 0.003, "Ambient fällt nach Mittag (" + hour + " h): " + diff);
                }
                maxLightStep = Math.max(maxLightStep, st.lightRadiance().sub(prevLight).length());
            }
            prevAmbient = st.ambientIntensity();
            prevLight = st.lightRadiance();
        }
        assertTrue(maxAmbientStep < 0.01, "Ambient-Sprung " + maxAmbientStep);
        assertTrue(maxLightStep < 0.01, "Licht-Sprung " + maxLightStep);
        SkyState midnight = cycle.evaluate(80.0, 0.0);
        SkyState noon = cycle.evaluate(80.0, 12.0);
        assertTrue(midnight.ambientIntensity() < 0.08 && noon.ambientIntensity() > 0.95);
        assertTrue(midnight.lightIntensity() < 0.01 && noon.lightIntensity() > 0.95);
    }

    @Test
    void sunriseAndSunsetAtTheEquinoxEquatorAreSixAndEighteenHours() {
        AstronomyCycle cycle = new AstronomyCycle(0.0);
        double rise = Double.NaN;
        double set = Double.NaN;
        double prev = cycle.evaluate(80.0, 0.0).sunElevation();
        for (int m = 1; m <= 24 * 60; m++) {
            double cur = cycle.evaluate(80.0, m / 60.0).sunElevation();
            if (prev < 0 && cur >= 0) {
                rise = m / 60.0;
            } else if (prev >= 0 && cur < 0) {
                set = m / 60.0;
            }
            prev = cur;
        }
        assertEquals(6.0, rise, 0.1);
        assertEquals(18.0, set, 0.1);
        assertTrue(Math.toDegrees(cycle.evaluate(80.0, 12.0).sunElevation()) > 89.0);
    }

    @Test
    void noonElevationFollowsLatitudeAndSeason() {
        AstronomyCycle cycle = new AstronomyCycle(48.0);
        double equinox = Math.toDegrees(cycle.evaluate(80.0, 12.0).sunElevation());
        double summer = Math.toDegrees(cycle.evaluate(171.0, 12.0).sunElevation());
        double winter = Math.toDegrees(cycle.evaluate(355.0, 12.0).sunElevation());
        assertEquals(42.0, equinox, 1.0);
        assertEquals(42.0 + 23.44, summer, 1.0);
        assertEquals(42.0 - 23.44, winter, 1.0);
        // Sonne steht mittags im Süden (Nordhalbkugel): Z-Komponente (Nord) negativ
        assertTrue(cycle.evaluate(80.0, 12.0).sunDirection().z() < 0.0);
    }

    @Test
    void lightColorIsWarmAtTheHorizonAndBluishMoonlightAtNight() {
        AstronomyCycle cycle = new AstronomyCycle(48.0, 80.0 - 14.77);
        SkyState low = null;
        for (int m = 0; m < 24 * 60 && low == null; m++) {
            SkyState st = cycle.evaluate(80.0, m / 60.0);
            if (m / 60.0 > 6.0 && Math.toDegrees(st.sunElevation()) > 3.0) {
                low = st;
            }
        }
        SkyState noon = cycle.evaluate(80.0, 12.0);
        assertTrue(low.lightColor().x() / low.lightColor().z() > noon.lightColor().x() / noon.lightColor().z() * 1.5);
        // Vollmond in der Nacht
        double bestMoon = 0.0;
        SkyState moonNight = null;
        for (int m = 0; m < 24 * 60; m++) {
            SkyState st = cycle.evaluate(80.0, m / 60.0);
            if (st.twilight() == TwilightPhase.NIGHT && st.lightIntensity() > bestMoon) {
                bestMoon = st.lightIntensity();
                moonNight = st;
            }
        }
        assertTrue(moonNight != null && bestMoon > 0.05 && bestMoon < 0.15, "Mondlicht " + bestMoon);
        assertTrue(moonNight.lightColor().z() > moonNight.lightColor().x());
        assertTrue(moonNight.moonIllumination() > 0.95);
        assertFalse(moonNight.shadowDirection().y() <= 0.0);
    }
}
