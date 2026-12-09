package de.swfdtf.graphics;

import de.swfdtf.graphics.BillboardShadowProxy.AlphaMask;
import de.swfdtf.graphics.BillboardShadowProxy.Proxy;
import de.swfdtf.graphics.BillboardShadowProxy.Sprite;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1633}: Ein 2D-Charakter wirft bei rotierendem Sonnenlicht einen korrekten, perspektivisch (schräg)
 * projizierten Silhouetten-Schatten auf 3D-Treppen.
 *
 * <p>Die lichtausgerichtete Alpha-Test-Proxy-Ebene wird in alle vier Cascades gerendert (CPU-Referenz von
 * {@link CascadedShadowMaps}). Geprüft wird (1) die Schattenfläche auf ebenem Boden gegen die analytische
 * Schrägprojektion {@code S·cot(E)} für 24 Sonnenazimute, (2) die Treppen-Schattenabfrage über die Cascades gegen den
 * exakten Lichtstrahl-Test für 12 Azimute, (3) dass das Proxy in jeder Cascade steckt, und (4) dass ein starres,
 * kamera-zugewandtes Billboard bei seitlichem Licht seinen Schatten verlöre.</p>
 */
class BillboardShadowProxyTest {

    private static final double FOV = 60.0;
    private static final double ASPECT = 16.0 / 9.0;
    private static final double NEAR = 0.1;
    private static final double FAR = 30.0;
    private static final Vec3 CAMERA = new Vec3(0.0, 1.7, 0.0);
    private static final Vec3 FORWARD = new Vec3(0.0, -0.1, -1.0).normalize();
    private static final double ELEVATION = Math.toRadians(45.0);
    private static final int TEX_W = 32;
    private static final int TEX_H = 64;

    /** Silhouette einer Figur im Kleid: Kopf, Rumpf, Rock (keine Lücken unterhalb der Texelgröße). */
    private static AlphaMask humanoid() {
        float[] alpha = new float[TEX_W * TEX_H];
        for (int y = 0; y < TEX_H; y++) {
            for (int x = 0; x < TEX_W; x++) {
                double u = (x + 0.5) / TEX_W;
                double v = (y + 0.5) / TEX_H;
                double dx = (u - 0.5) * 0.8;
                double dy = (v - 0.12) * 1.7;
                boolean head = dx * dx + dy * dy < 0.12 * 0.12;
                boolean torso = u > 0.28 && u < 0.72 && v > 0.25 && v < 0.6;
                boolean legs = v >= 0.6 && u > 0.3 && u < 0.7;
                alpha[y * TEX_W + x] = head || torso || legs ? 1.0f : 0.0f;
            }
        }
        return AlphaMask.fromAlpha(TEX_W, TEX_H, alpha, 0.5f);
    }

    private static double opaqueFraction(AlphaMask mask) {
        int n = 0;
        for (boolean b : mask.opaque()) {
            n += b ? 1 : 0;
        }
        return (double) n / mask.opaque().length;
    }

    private static Vec3 lightDir(double azimuthDeg, double elevation) {
        double az = Math.toRadians(azimuthDeg);
        return new Vec3(-Math.cos(elevation) * Math.sin(az), -Math.sin(elevation), -Math.cos(elevation) * Math.cos(az));
    }

    // ----------------------------------------------------------------------------------------------------- Treppe

    private static final int STEPS = 10;
    private static final double RISE = 0.2;
    private static final double RUN = 0.5;
    private static final double STAIR_Z0 = -6.0;
    private static final double HALF_WIDTH = 2.5;

    /** Treppenstufe {@code i}: {minX, minY, minZ, maxX, maxY, maxZ}. */
    private static double[] step(int i) {
        double zFar = STAIR_Z0 - RUN * (i + 1);
        double zNear = STAIR_Z0 - RUN * i;
        return new double[]{-HALF_WIDTH, 0.0, zFar, HALF_WIDTH, RISE * (i + 1), zNear};
    }

    private static double stairsHit(Vec3 o, Vec3 d, double maxT) {
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < STEPS; i++) {
            double[] b = step(i);
            double t0 = 0.0;
            double t1 = maxT;
            boolean miss = false;
            for (int axis = 0; axis < 3 && !miss; axis++) {
                double origin = o.component(axis);
                double dir = d.component(axis);
                if (Math.abs(dir) < 1e-12) {
                    miss = origin < b[axis] || origin > b[axis + 3];
                    continue;
                }
                double ta = (b[axis] - origin) / dir;
                double tb = (b[axis + 3] - origin) / dir;
                t0 = Math.max(t0, Math.min(ta, tb));
                t1 = Math.min(t1, Math.max(ta, tb));
                miss = t0 > t1;
            }
            if (!miss) {
                best = Math.min(best, t0);
            }
        }
        return best;
    }

    private static Sprite characterOnStairs(AlphaMask mask) {
        // Steht auf Stufe 4 (Trittfläche y = 1.0), Mitte der Stufe.
        return new Sprite(new Vec3(0.0, RISE * 5, STAIR_Z0 - RUN * 4.5), 0.8, 1.7, Vec3.UNIT_X, mask);
    }

    @Test
    void characterCastsACorrectObliqueSilhouetteShadowOntoStairsWhileTheSunRotates() {
        AlphaMask mask = humanoid();
        Sprite sprite = characterOnStairs(mask);
        BillboardShadowProxy withCharacter = new BillboardShadowProxy(BillboardShadowProxyTest::stairsHit)
                .add(sprite);
        BillboardShadowProxy stairsOnly = new BillboardShadowProxy(BillboardShadowProxyTest::stairsHit);
        CascadedShadowMaps csmWith = new CascadedShadowMaps(1024, 0.75, 20.0);
        CascadedShadowMaps csmWithout = new CascadedShadowMaps(1024, 0.75, 20.0);
        double worstPrecision = 1.0;
        double worstRecall = 1.0;
        int minTruth = Integer.MAX_VALUE;
        for (int az = 0; az < 360; az += 30) {
            Vec3 light = lightDir(az, ELEVATION);
            withCharacter.orient(light);
            csmWith.update(CAMERA, FORWARD, FOV, ASPECT, NEAR, FAR, light, withCharacter);
            csmWithout.update(CAMERA, FORWARD, FOV, ASPECT, NEAR, FAR, light, stairsOnly);
            Vec3 toLight = light.negate();
            int truth = 0;
            int found = 0;
            int predicted = 0;
            for (int i = 0; i < STEPS; i++) {
                double[] b = step(i);
                double top = b[4];
                for (double x = -HALF_WIDTH + 0.025; x < HALF_WIDTH; x += 0.05) {
                    for (double z = b[2] + 0.025; z < b[5]; z += 0.05) {
                        int[] r = classify(csmWith, csmWithout, withCharacter, new Vec3(x, top, z), Vec3.UNIT_Y,
                                toLight);
                        truth += r[1];
                        found += r[0] & r[1];
                        predicted += r[0];
                    }
                    for (double y = top - RISE + 0.025; y < top; y += 0.05) {
                        int[] r = classify(csmWith, csmWithout, withCharacter, new Vec3(x, y, b[5]), Vec3.UNIT_Z,
                                toLight);
                        truth += r[1];
                        found += r[0] & r[1];
                        predicted += r[0];
                    }
                }
            }
            worstRecall = Math.min(worstRecall, (double) found / truth);
            worstPrecision = Math.min(worstPrecision, (double) found / predicted);
            minTruth = Math.min(minTruth, truth);
        }
        System.out.printf("[#1633] Treppe, 12 Sonnenazimute (Charakter-Schatten allein, Cascade vs. exakter "
                + "Lichtstrahl): schlechtester Recall %.2f %%, schlechteste Präzision %.2f %%, min. Schattenpunkte "
                + "%d%n", worstRecall * 100, worstPrecision * 100, minTruth);
        assertTrue(minTruth > 100, "der Charakter wirft bei jedem Azimut einen Schatten: " + minTruth);
        assertTrue(worstRecall > 0.85, "Silhouette im Schatten: " + worstRecall);
        assertTrue(worstPrecision > 0.85, "kein Schatten außerhalb der Silhouette: " + worstPrecision);
    }

    /**
     * Liefert {Cascade-Zustand nur durch den Charakter, Wahrheit nur durch den Charakter} (je 0/1): der
     * Charakter-Anteil ist die Differenz zwischen Szene mit und ohne Charakter.
     */
    private static int[] classify(CascadedShadowMaps with, CascadedShadowMaps without, BillboardShadowProxy casters,
                                  Vec3 p, Vec3 normal, Vec3 toLight) {
        Vec3 origin = p.addScaled(normal, 0.01);
        boolean stairs = Double.isFinite(stairsHit(origin, toLight, 100.0));
        boolean proxyHit = false;
        for (Proxy proxy : casters.proxies()) {
            proxyHit |= Double.isFinite(BillboardShadowProxy.hitProxy(proxy, origin, toLight, 100.0));
        }
        double viewDepth = p.sub(CAMERA).dot(FORWARD);
        double bias = 0.5 * with.cascade(Math.max(0, with.selectCascade(viewDepth))).texelSize();
        boolean cascadeWith = with.shadowed(origin, viewDepth, bias) == 1;
        boolean cascadeWithout = without.shadowed(origin, viewDepth, bias) == 1;
        return new int[]{cascadeWith && !cascadeWithout ? 1 : 0, proxyHit && !stairs ? 1 : 0};
    }

    // --------------------------------------------------------------------------------------------- ebener Boden

    private static double groundShadowArea(CascadedShadowMaps csm, CascadedShadowMaps.CasterScene scene,
                                           double azimuth) {
        Vec3 light = lightDir(azimuth, ELEVATION);
        csm.update(CAMERA, FORWARD, FOV, ASPECT, NEAR, FAR, light, scene);
        double spacing = 0.02;
        int shadowed = 0;
        for (double x = -4.0; x < 4.0; x += spacing) {
            for (double z = -12.0; z < -4.0; z += spacing) {
                Vec3 p = new Vec3(x + spacing / 2, 0.0, z + spacing / 2);
                shadowed += csm.shadowed(p.add(new Vec3(0, 0.01, 0)), p.sub(CAMERA).dot(FORWARD), 0.0) == 1 ? 1 : 0;
            }
        }
        return shadowed * spacing * spacing;
    }

    @Test
    void shadowAreaOnTheGroundMatchesTheAnalyticObliqueProjectionForEverySunAzimuth() {
        AlphaMask mask = humanoid();
        Sprite sprite = new Sprite(new Vec3(0.0, 0.0, -8.0), 0.8, 1.7, Vec3.UNIT_X, mask);
        double expected = opaqueFraction(mask) * 0.8 * 1.7 / Math.tan(ELEVATION);
        BillboardShadowProxy casters = new BillboardShadowProxy(null).add(sprite);
        CascadedShadowMaps csm = new CascadedShadowMaps(1024, 0.75, 20.0);
        double worst = 0.0;
        for (int az = 0; az < 360; az += 15) {
            casters.orient(lightDir(az, ELEVATION));
            Vec3 normal = casters.proxies().get(0).normal();
            Vec3 towardSun = lightDir(az, ELEVATION).negate();
            assertEquals(1.0, normal.dot(new Vec3(towardSun.x(), 0, towardSun.z()).normalize()), 1e-9,
                    "Proxy-Normale zeigt zur Sonne");
            double area = groundShadowArea(csm, casters, az);
            worst = Math.max(worst, Math.abs(area / expected - 1.0));
        }
        System.out.printf("[#1633] Bodenschatten, 24 Azimute: größte Abweichung von der analytischen Fläche S*cot(E) "
                + "= %.2f %% (Soll %.3f m²)%n", worst * 100, expected);
        assertTrue(worst < 0.09, "Schattenfläche = analytische Schrägprojektion: " + worst);
    }

    @Test
    void aRigidCameraFacingBillboardWouldLoseItsShadowUnderSideLightWhichTheProxyPrevents() {
        AlphaMask mask = humanoid();
        Sprite sprite = new Sprite(new Vec3(0.0, 0.0, -8.0), 0.8, 1.7, Vec3.UNIT_X, mask);
        Proxy rigid = new Proxy(sprite, Vec3.UNIT_Z, Vec3.UNIT_X);
        CascadedShadowMaps csm = new CascadedShadowMaps(1024, 0.75, 20.0);
        double rigidArea = groundShadowArea(csm, (o, d, maxT) -> BillboardShadowProxy.hitProxy(rigid, o, d, maxT), 90);
        BillboardShadowProxy casters = new BillboardShadowProxy(null).add(sprite);
        casters.orient(lightDir(90, ELEVATION));
        double proxyArea = groundShadowArea(csm, casters, 90);
        System.out.printf("[#1633] Seitenlicht (Azimut 90): starres Billboard %.4f m², lichtausgerichtetes Proxy "
                + "%.3f m²%n", rigidArea, proxyArea);
        assertTrue(rigidArea < 0.1 * proxyArea, "starres Billboard kollabiert: " + rigidArea);
        double expected = opaqueFraction(mask) * 0.8 * 1.7 / Math.tan(ELEVATION);
        assertEquals(expected, proxyArea, 0.1 * expected, "Proxy behält die volle Silhouette");
    }

    @Test
    void proxyIsRenderedIntoAllFourCascades() {
        AlphaMask solid = new AlphaMask(1, 1, new boolean[]{true});
        Sprite wall = new Sprite(new Vec3(0.0, 0.0, -6.0), 3.0, 3.0, Vec3.UNIT_X, solid);
        BillboardShadowProxy casters = new BillboardShadowProxy(null).add(wall);
        Vec3 light = lightDir(40, ELEVATION);
        casters.orient(light);
        CascadedShadowMaps csm = new CascadedShadowMaps(512, 0.75, 20.0);
        csm.update(CAMERA, FORWARD, FOV, ASPECT, NEAR, FAR, light, casters);
        Vec3 up = Math.abs(light.y()) > 0.99 ? Vec3.UNIT_Z : Vec3.UNIT_Y;
        Vec3 lightRight = up.cross(light).normalize();
        Vec3 lightUp = light.cross(lightRight).normalize();
        Vec3 behind = new Vec3(0.0, 1.5, -6.0).addScaled(light, 0.4);
        for (int i = 0; i < CascadedShadowMaps.CASCADE_COUNT; i++) {
            CascadedShadowMaps.Cascade c = csm.cascade(i);
            assertTrue(BillboardShadowProxy.overlapsCascade(casters.proxies().get(0), c, lightRight, lightUp),
                    "Proxy liegt im Fenster der Cascade " + i);
            double viewDepth = 0.5 * (c.splitNear() + c.splitFar());
            assertEquals(1, csm.shadowed(behind, viewDepth, 0.0), "Proxy-Tiefe in Cascade " + i);
        }
    }

    @Test
    void proxyOrientationFallsBackToTheCameraAxisUnderVerticalLight() {
        Sprite sprite = new Sprite(Vec3.ZERO, 1.0, 1.0, Vec3.UNIT_X, new AlphaMask(1, 1, new boolean[]{true}));
        Proxy p = BillboardShadowProxy.orientProxy(sprite, new Vec3(0, -1, 0));
        assertEquals(0.0, p.normal().dot(Vec3.UNIT_X), 1e-9);
        assertTrue(p.right().dot(Vec3.UNIT_X) > 0.99, "Cutout wird nicht gespiegelt");
    }
}
