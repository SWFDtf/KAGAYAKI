package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1654}: glTF-Erweiterungen verlustfrei laden und mehrfache Keulen. */
class Ch04LayeredPbrTest {

    @TempDir
    Path dir;

    private GltfModel load() throws IOException {
        String json = """
                {"asset":{"version":"2.0"},
                 "extensionsUsed":["KHR_materials_clearcoat","KHR_materials_sheen","KHR_materials_iridescence"],
                 "extensionsRequired":["KHR_materials_clearcoat","KHR_materials_sheen","KHR_materials_iridescence"],
                 "images":[{"uri":"data:image/png;base64,AAAA"},{"uri":"data:image/png;base64,AAAA"}],
                 "textures":[{"source":1},{"source":0}],
                 "materials":[{"extensions":{
                  "KHR_materials_clearcoat":{"clearcoatFactor":0.9,"clearcoatRoughnessFactor":0.07,
                   "clearcoatTexture":{"index":0},"clearcoatRoughnessTexture":{"index":1,"texCoord":1},
                   "clearcoatNormalTexture":{"index":0,"scale":0.5}},
                  "KHR_materials_sheen":{"sheenColorFactor":[0.2,0.3,0.4],"sheenRoughnessFactor":0.6,
                   "sheenColorTexture":{"index":1},"sheenRoughnessTexture":{"index":0,"texCoord":1}},
                  "KHR_materials_iridescence":{"iridescenceFactor":0.8,"iridescenceIor":1.45,
                   "iridescenceThicknessMinimum":150,"iridescenceThicknessMaximum":520,
                   "iridescenceTexture":{"index":0},"iridescenceThicknessTexture":{"index":1}}}},
                  {"extensions":{"KHR_materials_iridescence":{}}}]}""";
        Path file = dir.resolve("m.gltf");
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return GltfImporter.load(file);
    }

    @Test
    void allFactorsAndTextureReferencesSurviveImport() throws IOException {
        GltfModel model = load();
        GltfMaterialExtensions e = model.materialExtensions(0);
        assertEquals(new GltfMaterialExtensions.Clearcoat(0.9f, ref(0, 1, 0, 1f), 0.07f, ref(1, 0, 1, 1f),
                ref(0, 1, 0, 0.5f)), e.clearcoat());
        assertEquals(new GltfMaterialExtensions.Sheen(0.2f, 0.3f, 0.4f, ref(1, 0, 0, 1f), 0.6f, ref(0, 1, 1, 1f)),
                e.sheen());
        assertEquals(new GltfMaterialExtensions.Iridescence(0.8f, ref(0, 1, 0, 1f), 1.45f, 150f, 520f,
                ref(1, 0, 0, 1f)), e.iridescence());
        GltfMaterialExtensions defaults = model.materialExtensions(1);
        assertNull(defaults.clearcoat());
        assertNull(defaults.sheen());
        assertEquals(new GltfMaterialExtensions.Iridescence(0f, null, 1.3f, 100f, 400f, null),
                defaults.iridescence());
    }

    private static GltfMaterialExtensions.TextureRef ref(int texture, int image, int texCoord, float scale) {
        return new GltfMaterialExtensions.TextureRef(texture, image, texCoord, scale);
    }

    private static double[] at(double theta, LayeredPbr.Layers layers) {
        double[] n = {0, 0, 1};
        double[] v = {-Math.sin(0.3), 0, Math.cos(0.3)};
        double[] l = {Math.sin(0.3 + theta), 0, Math.cos(0.3 + theta)};
        return LayeredPbr.shade(n, v, l, new double[] {0.8, 0.8, 0.8}, 0.55, 1.0, layers);
    }

    @Test
    void coatAddsNarrowPeakOnTopOfBroadBaseLobe() {
        LayeredPbr.Layers plain = new LayeredPbr.Layers(0, 0, 0, 0, 0, 0, 0, 1.3f, 0);
        LayeredPbr.Layers coated = new LayeredPbr.Layers(1, 0.08f, 0, 0, 0, 0, 0, 1.3f, 0);
        assertTrue(at(0, coated)[0] > 5 * at(0, plain)[0], "scharfe Lackkeule");
        double shoulder = at(0.4, coated)[0];
        assertTrue(shoulder > 0.7 * at(0.4, plain)[0] && shoulder > 0.05 * at(0, plain)[0], "breite Basiskeule bleibt");
        double[] up = {0, 0, 1};
        double[] iridescent = LayeredPbr.shade(up, up, up, new double[] {0.5, 0.5, 0.5}, 0.3, 0.0,
                new LayeredPbr.Layers(0, 0, 0, 0, 0, 0, 1, 2.0f, 400));
        assertTrue(Math.abs(iridescent[0] - iridescent[2]) > 0.02, "farbige Interferenz bei grauer Basis");
    }

    @Test
    void sheenBrightensDarkBaseAtGrazingAngle() {
        double[] n = {0, 0, 1};
        double[] v = {-Math.sin(1.3), 0, Math.cos(1.3)};
        double[] l = {Math.sin(1.3), 0.3, Math.cos(1.3)};
        double len = Math.sqrt(l[0] * l[0] + l[1] * l[1] + l[2] * l[2]);
        double[] toLight = {l[0] / len, l[1] / len, l[2] / len};
        double[] black = {0.02, 0.02, 0.02};
        double[] dir = {-v[0], v[1], v[2]};
        double[] side = {Math.sin(0.2), toLight[1], toLight[2]};
        double sideLen = Math.sqrt(side[0] * side[0] + side[1] * side[1] + side[2] * side[2]);
        double[] back = {side[0] / sideLen, side[1] / sideLen, side[2] / sideLen};
        LayeredPbr.Layers plain = new LayeredPbr.Layers(0, 0, 0, 0, 0, 0, 0, 1.3f, 0);
        LayeredPbr.Layers velvet = new LayeredPbr.Layers(0, 0, 0.8f, 0.4f, 0.2f, 0.6f, 0, 1.3f, 0);
        double[] retro = dir[2] > 0 ? v : back;
        assertTrue(LayeredPbr.shade(n, v, retro, black, 0.9, 0, velvet)[0]
                > 2 * LayeredPbr.shade(n, v, retro, black, 0.9, 0, plain)[0]);
    }
}
