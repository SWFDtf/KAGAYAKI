package de.swfdtf.graphics;

import de.swfdtf.graphics.SpriteNormalRimLighting.Light;
import de.swfdtf.graphics.SpriteNormalRimLighting.Params;
import de.swfdtf.graphics.SpriteNormalRimLighting.Sprite;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1646}: Ein seitlich vorbeigetragenes Punktlicht lässt Normal-Map-Falten und Rim-Kante auf der
 * 2D-Figur physikalisch wandern.
 */
class SpriteNormalRimLightingTest {

    static final int N = 64;
    static final double PPU = 16.0;
    static final double RADIUS_PX = 24.0;
    static final double SPRITE_DEPTH = 5.0;

    /** Scheibe mit senkrechten Falten: {@code n.x = 0,6·sin(2π·x/16)}. */
    static Sprite figure() {
        float[] albedo = new float[4 * N * N];
        float[] normal = new float[3 * N * N];
        float[] emissive = new float[4 * N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                double dx = x + 0.5 - N / 2.0;
                double dy = y + 0.5 - N / 2.0;
                boolean in = Math.hypot(dx, dy) <= RADIUS_PX;
                albedo[4 * i] = in ? 0.8f : 0f;
                albedo[4 * i + 1] = in ? 0.7f : 0f;
                albedo[4 * i + 2] = in ? 0.6f : 0f;
                albedo[4 * i + 3] = in ? 1f : 0f;
                double nx = 0.6 * Math.sin(2.0 * Math.PI * (x + 0.5) / 16.0);
                double nz = Math.sqrt(1.0 - nx * nx);
                normal[3 * i] = (float) (nx * 0.5 + 0.5);
                normal[3 * i + 1] = 0.5f;
                normal[3 * i + 2] = (float) (nz * 0.5 + 0.5);
                // Emissive-Maske: kleines leuchtendes Auge
                boolean eye = Math.hypot(x + 0.5 - 40.0, y + 0.5 - 24.0) <= 2.5;
                emissive[4 * i] = 2.0f;
                emissive[4 * i + 1] = 1.0f;
                emissive[4 * i + 2] = 0.2f;
                emissive[4 * i + 3] = eye ? 1f : 0f;
            }
        }
        return new Sprite(N, N, albedo, normal, emissive, PPU, SPRITE_DEPTH);
    }

    static Light lightAt(double x) {
        return new Light(new Vec3(x, 0.0, 1.5), 4f, 4f, 4f, 12.0);
    }

    static double luminance(float[] img, int i) {
        return (img[4 * i] + img[4 * i + 1] + img[4 * i + 2]) / 3.0;
    }

    private static double ratioAt(Sprite s, Params p, double lx) {
        double[] f = flankBrightness(s, SpriteNormalRimLighting.render(s, List.of(lightAt(lx)), null, p));
        return f[0] / f[1];
    }

    /** Mittlere Helligkeit der Flanken, die nach links bzw. rechts geneigt sind ({@code [links, rechts]}). */
    static double[] flankBrightness(Sprite s, float[] img) {
        double left = 0;
        double right = 0;
        int nl = 0;
        int nr = 0;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                if (s.albedo()[4 * i + 3] < 1f || Math.abs(x + 0.5 - N / 2.0) > 14.0
                        || Math.abs(y + 0.5 - N / 2.0) > 6.0) {
                    continue;
                }
                double nx = s.normal()[3 * i] * 2.0 - 1.0;
                if (nx < -0.4) {
                    left += luminance(img, i);
                    nl++;
                } else if (nx > 0.4) {
                    right += luminance(img, i);
                    nr++;
                }
            }
        }
        return new double[]{left / nl, right / nr};
    }

    @Test
    void foldFlanksFollowTheLightAcrossTheFigure() {
        Sprite s = figure();
        Params p = Params.defaults().withRimIntensity(0.0);
        double previousRatio = Double.MAX_VALUE;
        // Streng monoton, solange beide Flanken noch Licht bekommen (Licht innerhalb ±2 m, Neigung ±37°).
        for (double lx = -2.0; lx <= 2.0001; lx += 0.5) {
            double[] f = flankBrightness(s, SpriteNormalRimLighting.render(s, List.of(lightAt(lx)), null, p));
            double ratio = f[0] / f[1];
            assertTrue(ratio < previousRatio, "Verhältnis links/rechts fällt monoton, Licht x=" + lx);
            previousRatio = ratio;
        }
        double ratioLeft = ratioAt(s, p, -6.0);
        double ratioMid = ratioAt(s, p, 0.0);
        double ratioRight = ratioAt(s, p, 6.0);
        System.out.printf("[#1646] Flanken-Verhältnis links/rechts: Licht links %.3f, Mitte %.3f, rechts %.3f%n",
                ratioLeft, ratioMid, ratioRight);
        assertTrue(ratioLeft > 1.3, "Licht links beleuchtet die linken Flanken stärker");
        assertEquals(1.0, ratioMid, 0.02, "frontales Licht: symmetrisch");
        assertTrue(ratioRight < 1.0 / 1.3, "Licht rechts beleuchtet die rechten Flanken stärker");
    }

    @Test
    void shadingMatchesIndependentLambertReference() {
        Sprite s = figure();
        Params p = Params.defaults().withRimIntensity(0.0);
        Light light = lightAt(-3.0);
        float[] img = SpriteNormalRimLighting.render(s, List.of(light), null, p);
        int checked = 0;
        for (int y = 20; y < 44; y += 3) {
            for (int x = 20; x < 44; x += 3) {
                int i = y * N + x;
                double px = (x + 0.5 - N / 2.0) / PPU;
                double py = (N / 2.0 - (y + 0.5)) / PPU;
                double nx = s.normal()[3 * i] * 2.0 - 1.0;
                double nz = s.normal()[3 * i + 2] * 2.0 - 1.0;
                double len = Math.sqrt(nx * nx + nz * nz);
                double lx = light.position().x() - px;
                double ly = light.position().y() - py;
                double lz = light.position().z();
                double dist = Math.sqrt(lx * lx + ly * ly + lz * lz);
                double ndl = Math.max((nx * lx + nz * lz) / (len * dist), 0.0);
                double att = Math.pow(Math.max(1.0 - Math.pow(dist / light.radius(), 2.0), 0.0), 2.0);
                double expected = 0.8 * 0.1 + 0.8 * 4.0 * ndl * att;
                if (Math.hypot(x + 0.5 - 40.0, y + 0.5 - 24.0) <= 2.5) {
                    continue;
                }
                assertEquals(expected, img[4 * i], 1e-5, "Pixel " + x + "," + y);
                checked++;
            }
        }
        assertTrue(checked > 40);
    }

    /** Rim-Anteil = Bild mit Rim minus Bild ohne Rim. */
    static float[] rimOnly(Sprite s, double lx, float[] sceneDepth) {
        List<Light> lights = List.of(lightAt(lx));
        float[] with = SpriteNormalRimLighting.render(s, lights, sceneDepth, Params.defaults());
        float[] without = SpriteNormalRimLighting.render(s, lights, sceneDepth,
                Params.defaults().withRimIntensity(0.0));
        float[] out = new float[N * N];
        for (int i = 0; i < out.length; i++) {
            out[i] = with[4 * i] - without[4 * i];
        }
        return out;
    }

    static double centroidX(float[] rim) {
        double sum = 0;
        double weighted = 0;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double v = rim[y * N + x];
                sum += v;
                weighted += v * (x + 0.5 - N / 2.0);
            }
        }
        return sum > 0 ? weighted / sum : 0.0;
    }

    static double sum(float[] rim) {
        double sum = 0;
        for (float v : rim) {
            sum += v;
        }
        return sum;
    }

    @Test
    void rimEdgeTravelsAroundTheSilhouetteWithTheLight() {
        Sprite s = figure();
        double left = 0;
        double right = 0;
        for (double lx = -6.0; lx <= 6.0001; lx += 0.5) {
            float[] rim = rimOnly(s, lx, null);
            double c = centroidX(rim);
            if (Math.abs(lx) <= 1.0) {
                assertEquals(0.0, sum(rim), 1e-6, "Licht über der Figur: kein freiliegender Rim, Licht x=" + lx);
            } else if (Math.abs(lx) < 2.0) {
                continue;
            } else if (lx < 0) {
                assertTrue(c < -RADIUS_PX * 0.5, "Rim links, wenn das Licht links steht, x=" + lx + ": " + c);
            } else {
                assertTrue(c > RADIUS_PX * 0.5, "Rim rechts, wenn das Licht rechts steht, x=" + lx + ": " + c);
            }
            assertEquals(-c, centroidX(rimOnly(s, -lx, null)), 0.5, "spiegelsymmetrisch, Licht x=" + lx);
            if (lx == -6.0) {
                left = c;
            } else if (lx == 6.0) {
                right = c;
            }
        }
        System.out.printf("[#1646] Rim-Schwerpunkt: Licht links %.2f px, Licht rechts %.2f px (Radius %.0f px)%n", left,
                right, RADIUS_PX);
    }

    @Test
    void rimIsDepthCheckedAndHiddenByNearerOccluders() {
        Sprite s = figure();
        float[] sceneFar = new float[N * N];
        Arrays.fill(sceneFar, 50.0f);
        float[] sceneNear = sceneFar.clone();
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < 32; x++) {
                sceneNear[y * N + x] = 2.0f;
            }
        }
        double open = sum(rimOnly(s, -6.0, sceneFar));
        double blocked = sum(rimOnly(s, -6.0, sceneNear));
        double slightlyBehind = sum(rimOnly(s, -6.0, filled(5.1f)));
        double fullyBehind = sum(rimOnly(s, -6.0, filled(5.5f)));
        System.out.printf("[#1646] Rim-Summe: frei %.2f, durch näheres Objekt verdeckt %.2f, Hintergrund 0,1 m "
                + "dahinter %.2f, 0,5 m dahinter %.2f%n", open, blocked, slightlyBehind, fullyBehind);
        assertTrue(open > 1.0);
        assertEquals(0.0, sumRegion(rimOnly(s, -6.0, sceneNear), 0, 30), 1e-9, "linke Kante verdeckt: kein Rim");
        assertTrue(blocked < open * 0.15, "verdeckte Kante erzeugt kaum Rim: " + blocked + " von " + open);
        assertTrue(slightlyBehind > 0.0 && slightlyBehind < fullyBehind, "Tiefenunterschied skaliert den Rim weich");
    }

    private static double sumRegion(float[] rim, int fromX, int toX) {
        double sum = 0;
        for (int y = 0; y < N; y++) {
            for (int x = fromX; x < toX; x++) {
                sum += rim[y * N + x];
            }
        }
        return sum;
    }

    private static float[] filled(float depth) {
        float[] d = new float[N * N];
        Arrays.fill(d, depth);
        return d;
    }

    @Test
    void emissiveMaskIsAddedUnlitAndIndependentOfLights() {
        Sprite s = figure();
        float[] dark = SpriteNormalRimLighting.render(s, List.of(), null, Params.defaults());
        int eye = 24 * N + 40;
        assertEquals(0.8 * 0.1 + 2.0, dark[4 * eye], 1e-6);
        assertEquals(0.7 * 0.1 + 1.0, dark[4 * eye + 1], 1e-6);
        assertEquals(0.6 * 0.1 + 0.2, dark[4 * eye + 2], 1e-6);
        float[] lit = SpriteNormalRimLighting.render(s, List.of(lightAt(0.0)), null, Params.defaults());
        assertTrue(lit[4 * eye] > dark[4 * eye], "Licht kommt zur Emission hinzu");
    }

    @Test
    void invalidInputsAreRejected() {
        Sprite s = figure();
        assertThrows(IllegalArgumentException.class, () -> SpriteNormalRimLighting.render(s,
                List.of(lightAt(0), lightAt(1), lightAt(2), lightAt(3), lightAt(4)), null, Params.defaults()));
        assertThrows(IllegalArgumentException.class, () -> new Sprite(2, 2, new float[3], new float[12],
                new float[16], 1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Params(0.1, 3, 1, 0.0, 3));
    }
}
