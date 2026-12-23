package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanzprüfungen zu {@code #1487}, {@code #1488}, {@code #1490} und {@code #1498}. */
class Ch03DeformAndBlendTest {

    @Test
    void squashStretchKeepsAreaAlongArbitraryVectors() {
        double[] quad = {-37, -91, 37, -91, 37, 91, -37, 91};
        SquashStretchNode node = new SquashStretchNode();
        for (int deg = 0; deg < 360; deg += 7) {
            for (double factor : new double[] {2.0, 0.5}) {
                node.deform(Math.cos(Math.toRadians(deg)), Math.sin(Math.toRadians(deg)), factor);
                assertEquals(area(quad), area(node.transform(quad, 3, 5)), 1e-5);
            }
        }
        double[] stretched = node.deform(1, 1, 2.0).transform(new double[] {1, 1}, 0, 0);
        assertEquals(2.0, stretched[0], 1e-12, "Streckung entlang des Vektors");
    }

    @Test
    void tiledMeshAdaptsRepeatsWithoutEdgeDistortion() {
        TiledMeshSprite sprite = new TiledMeshSprite(48, 48, 16, 16, 16, 16, 2f);
        int previous = 0;
        for (float width : new float[] {96, 150, 301, 640}) {
            TiledMeshSprite.Mesh mesh = sprite.build(width, 130);
            float[] v = mesh.vertices();
            for (int q = 0; q < v.length; q += 16) {
                float dx = v[q + 4] - v[q];
                float dy = v[q + 9] - v[q + 1];
                float du = (v[q + 6] - v[q + 2]) * 48;
                float dv = (v[q + 11] - v[q + 3]) * 48;
                boolean leftOrRight = v[q] < 32 || v[q] >= width - 32;
                boolean topOrBottom = v[q + 1] < 32 || v[q + 1] >= 130 - 32;
                if (leftOrRight || topOrBottom) {
                    assertEquals(dx / 2f, du, 1e-3, "Texeldichte X am Rand");
                    assertEquals(dy / 2f, dv, 1e-3, "Texeldichte Y am Rand");
                }
            }
            assertEquals((int) Math.ceil((width - 64) / 32f), mesh.repeatsX());
            assertTrue(mesh.repeatsX() >= previous);
            previous = mesh.repeatsX();
            assertEquals(mesh.vertices().length / 16 * 6, mesh.indices().length);
        }
        assertEquals(18, previous);
    }

    @Test
    void springBonesSwingAndSettleAfterSuddenStop() {
        Skeleton2D skeleton = new Skeleton2D();
        BoneNode2D hair = skeleton.addBone("hair", null, 40);
        hair.setLocal(0, 0, -Math.PI / 2, 1, 1);
        SpringBoneSystem2D springs = new SpringBoneSystem2D(skeleton);
        springs.attach(hair, SpringBoneSystem2D.Params.defaults());
        for (int i = 0; i < 300; i++) {
            springs.update(1.0 / 60, 200, 0, 0, 0);
        }
        double rest = -Math.PI / 2;
        assertEquals(rest, hair.rotation(), 1e-2, "bei gleichförmiger Fahrt eingeschwungen");
        double[] offsets = new double[240];
        for (int i = 0; i < offsets.length; i++) {
            springs.update(1.0 / 60, 0, 0, 0, 0);
            offsets[i] = hair.rotation() - rest;
        }
        double early = 0;
        double late = 0;
        int signChanges = 0;
        for (int i = 1; i < offsets.length; i++) {
            if (offsets[i] * offsets[i - 1] < 0) {
                signChanges++;
            }
            if (i < 30) {
                early = Math.max(early, Math.abs(offsets[i]));
            } else if (i >= 60 && i < 90) {
                late = Math.max(late, Math.abs(offsets[i]));
            }
        }
        assertTrue(early > 0.2, "deutlicher Nachschwung: " + early);
        assertTrue(signChanges >= 2, "schwingt durch die Ruhelage: " + signChanges);
        assertTrue(late < early / 4, "klingt ab: " + late);
        assertTrue(springs.isAtRest(), "kommt zur Ruhe");
    }

    @Test
    void zoneChangeBlendsLutBloomAndVignetteWithoutJump() {
        PostFxComposer a = new PostFxComposer(64, 64);
        a.addPass(PostFxComposer.PassSpec.chain("lut"));
        a.addPass(PostFxComposer.PassSpec.chain("bloom"));
        PostFxComposer b = new PostFxComposer(64, 64);
        b.addPass(PostFxComposer.PassSpec.chain("lut"));
        b.addPass(PostFxComposer.PassSpec.chain("vignette"));
        PostFxProfileBlender.Profile day = PostFxProfileBlender.Profile.of(a,
                Map.of("bloom.intensity", new float[] {1f}), "day");
        PostFxProfileBlender.Profile night = PostFxProfileBlender.Profile.of(b,
                Map.of("vignette.strength", new float[] {0.8f}, "bloom.intensity", new float[] {9f}), "night");
        assertFalse(night.uniforms().containsKey("bloom.intensity"), "Pass fehlt im Graphen");
        PostFxProfileBlender blender = new PostFxProfileBlender(day, Map.of());
        blender.transitionTo(night, 1.0);
        float bloom = 1f;
        float vignette = 0f;
        float lut = 0f;
        for (int frame = 0; frame < 60; frame++) {
            if (frame == 20) {
                blender.transitionTo(night, 40.0 / 60);
            }
            PostFxProfileBlender.Profile p = blender.update(1.0 / 60);
            float nextBloom = p.uniforms().containsKey("bloom.intensity") ? p.uniforms().get("bloom.intensity")[0] : 0;
            float nextVignette = p.uniforms().get("vignette.strength")[0];
            float nextLut = p.lutWeights().getOrDefault("night", 0f);
            assertTrue(Math.abs(nextBloom - bloom) < 0.06f, "Bloom-Sprung bei " + frame);
            assertTrue(Math.abs(nextVignette - vignette) < 0.05f, "Vignette-Sprung bei " + frame);
            assertTrue(Math.abs(nextLut - lut) < 0.06f, "LUT-Sprung bei " + frame);
            assertEquals(1f, p.lutWeights().values().stream().reduce(0f, Float::sum), 1e-5f);
            bloom = nextBloom;
            vignette = nextVignette;
            lut = nextLut;
        }
        assertFalse(blender.isBlending());
        assertEquals(0.8f, vignette);
        assertEquals(1f, lut);
        assertEquals(0f, bloom);
    }

    private static double area(double[] p) {
        double sum = 0;
        for (int i = 0; i < p.length; i += 2) {
            int j = (i + 2) % p.length;
            sum += p[i] * p[j + 1] - p[j] * p[i + 1];
        }
        return Math.abs(sum) / 2;
    }
}
